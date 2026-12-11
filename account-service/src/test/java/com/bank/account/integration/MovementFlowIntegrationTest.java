package com.bank.account.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.bank.account.TestcontainersConfiguration;
import com.bank.account.application.event.CustomerEvent;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class MovementFlowIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Test
    void customerEvent_thenAccountAndMovements_endToEnd() {
        publish("customer.created", new CustomerEvent("CREATED", 1L, "it-mmontalvo",
                "Marianela Montalvo", true, Instant.now()));
        awaitAccountCreated("700225", "Corriente", "100", "it-mmontalvo");

        ResponseEntity<Map> deposit = movement("700225", "600");
        assertThat(deposit.getStatusCode().value()).isEqualTo(201);
        assertThat(number(deposit.getBody().get("saldo"))).isEqualByComparingTo("700.00");

        ResponseEntity<Map> withdrawal = movement("700225", "-701");
        assertThat(withdrawal.getStatusCode().value()).isEqualTo(422);
        assertThat(withdrawal.getBody().get("detail")).isEqualTo("Saldo no disponible");

        String today = LocalDate.now(ZoneOffset.UTC).toString();
        ResponseEntity<Map> report = rest.getForEntity(
                "/api/reportes?fecha=" + today + "," + today + "&cliente=it-mmontalvo", Map.class);
        assertThat(report.getStatusCode().value()).isEqualTo(200);
        List<Map<String, Object>> rows = (List<Map<String, Object>>) report.getBody().get("movimientos");
        assertThat(rows).hasSize(1);
        assertThat(number(rows.get(0).get("Saldo Disponible"))).isEqualByComparingTo("700.00");
    }

    @Test
    void concurrentWithdrawals_doNotLoseUpdates() throws Exception {
        publish("customer.created", new CustomerEvent("CREATED", 2L, "it-concurrent",
                "Concurrent Customer", true, Instant.now()));
        awaitAccountCreated("700226", "Ahorros", "1000", "it-concurrent");

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> futures = List.of(
                    pool.submit(() -> withdrawAfter(start)),
                    pool.submit(() -> withdrawAfter(start)));
            start.countDown();
            List<Integer> statuses = List.of(futures.get(0).get(30, TimeUnit.SECONDS),
                    futures.get(1).get(30, TimeUnit.SECONDS));
            assertThat(statuses).containsExactlyInAnyOrder(201, 422);
        } finally {
            pool.shutdownNow();
        }

        ResponseEntity<Map> account = rest.getForEntity("/api/cuentas/700226", Map.class);
        assertThat(number(account.getBody().get("saldoDisponible"))).isEqualByComparingTo("400.00");
    }

    @Test
    void customerDeletedEvent_deactivatesAccounts() {
        publish("customer.created", new CustomerEvent("CREATED", 3L, "it-deleted",
                "Deleted Customer", true, Instant.now()));
        awaitAccountCreated("700227", "Ahorros", "100", "it-deleted");

        publish("customer.deleted", new CustomerEvent("DELETED", 3L, "it-deleted",
                "Deleted Customer", false, Instant.now().plusSeconds(5)));
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Map<?, ?> body = rest.getForEntity("/api/cuentas/700227", Map.class).getBody();
            assertThat(body.get("estado")).isEqualTo(false);
        });

        ResponseEntity<Map> inactiveAccount = movement("700227", "10");
        assertThat(inactiveAccount.getStatusCode().value()).isEqualTo(422);
        assertThat(inactiveAccount.getBody().get("detail")).isEqualTo("Cuenta inactiva");

        ResponseEntity<Map> inactiveCustomer = createAccount("700228", "Ahorros", "0", "it-deleted");
        assertThat(inactiveCustomer.getStatusCode().value()).isEqualTo(422);
        assertThat(inactiveCustomer.getBody().get("detail")).isEqualTo("Cliente inactivo");
    }

    private int withdrawAfter(CountDownLatch start) throws InterruptedException {
        start.await();
        return movement("700226", "-600").getStatusCode().value();
    }

    private void publish(String routingKey, CustomerEvent event) {
        rabbitTemplate.convertAndSend("customer.events", routingKey, event);
    }

    private void awaitAccountCreated(String number, String type, String initial, String clientId) {
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(createAccount(number, type, initial, clientId).getStatusCode().value())
                        .isEqualTo(201));
    }

    private ResponseEntity<Map> createAccount(String number, String type, String initial, String clientId) {
        return rest.postForEntity("/api/cuentas", Map.of("numeroCuenta", number, "tipoCuenta", type,
                "saldoInicial", new BigDecimal(initial), "estado", true, "clienteId", clientId), Map.class);
    }

    private ResponseEntity<Map> movement(String number, String value) {
        return rest.postForEntity("/api/movimientos",
                Map.of("numeroCuenta", number, "valor", new BigDecimal(value)), Map.class);
    }

    private static BigDecimal number(Object o) {
        return new BigDecimal(o.toString());
    }
}
