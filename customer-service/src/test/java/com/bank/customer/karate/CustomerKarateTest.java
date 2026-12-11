package com.bank.customer.karate;

import com.bank.customer.TestcontainersConfiguration;
import com.intuit.karate.junit5.Karate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class CustomerKarateTest {

    @LocalServerPort
    private int port;

    @Karate.Test
    Karate clientes() {
        return Karate.run("classpath:karate/clientes.feature")
                .systemProperty("baseUrl", "http://localhost:" + port + "/api");
    }
}
