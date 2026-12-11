package com.bank.account.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.bank.account.application.event.CustomerEvent;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

class CustomerEventConversionTest {

    private static final String JSON = "{\"type\":\"CREATED\",\"customerId\":1,\"clientId\":\"jlema\","
            + "\"name\":\"Jose Lema\",\"active\":true,\"occurredAt\":\"2026-12-11T10:00:00Z\"}";

    @Test
    void foreignTypeIdHeader_isIgnoredAndListenerTypeIsUsed() {
        Jackson2JsonMessageConverter converter =
                RabbitConfig.buildJsonConverter(JsonMapper.builder().findAndAddModules().build());
        MessageProperties props = new MessageProperties();
        props.setContentType("application/json");
        props.setHeader("__TypeId__", "com.bank.customer.domain.event.CustomerEvent");
        props.setInferredArgumentType(CustomerEvent.class);
        Message message = new Message(JSON.getBytes(StandardCharsets.UTF_8), props);

        Object result = converter.fromMessage(message);

        assertThat(result).isEqualTo(new CustomerEvent(
                "CREATED", 1L, "jlema", "Jose Lema", true, Instant.parse("2026-12-11T10:00:00Z")));
    }
}
