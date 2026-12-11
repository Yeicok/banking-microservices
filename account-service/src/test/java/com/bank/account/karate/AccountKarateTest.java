package com.bank.account.karate;

import static org.awaitility.Awaitility.await;

import com.bank.account.TestcontainersConfiguration;
import com.bank.account.application.event.CustomerEvent;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import com.intuit.karate.junit5.Karate;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class AccountKarateTest {

    @LocalServerPort
    private int port;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private CustomerSnapshotRepository snapshots;

    @Karate.Test
    Karate cuentasMovimientos() {
        publishCustomer("jlema", 1L, "Jose Lema");
        publishCustomer("mmontalvo", 2L, "Marianela Montalvo");
        publishCustomer("josorio", 3L, "Juan Osorio");
        return Karate.run("classpath:karate/cuentas-movimientos.feature")
                .systemProperty("baseUrl", "http://localhost:" + port + "/api")
                .systemProperty("today", LocalDate.now(ZoneOffset.UTC).toString());
    }

    private void publishCustomer(String clientId, long id, String name) {
        rabbitTemplate.convertAndSend("customer.events", "customer.created",
                new CustomerEvent("CREATED", id, clientId, name, true, Instant.now()));
        await().atMost(Duration.ofSeconds(10))
                .until(() -> snapshots.findByClientId(clientId).isPresent());
    }
}
