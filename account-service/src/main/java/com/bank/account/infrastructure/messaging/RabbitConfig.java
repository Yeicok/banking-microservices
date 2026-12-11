package com.bank.account.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "customer.events";
    public static final String QUEUE = "account-service.customer-events";
    public static final String DLX = "customer.events.dlx";
    public static final String DLQ = "account-service.customer-events.dlq";

    @Bean
    TopicExchange customerEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    FanoutExchange customerEventsDeadLetterExchange() {
        return new FanoutExchange(DLX, true, false);
    }

    @Bean
    Queue customerEventsQueue() {
        return QueueBuilder.durable(QUEUE).withArgument("x-dead-letter-exchange", DLX).build();
    }

    @Bean
    Queue customerEventsDeadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding customerEventsBinding(Queue customerEventsQueue, TopicExchange customerEventsExchange) {
        return BindingBuilder.bind(customerEventsQueue).to(customerEventsExchange).with("customer.*");
    }

    @Bean
    Binding customerEventsDeadLetterBinding(Queue customerEventsDeadLetterQueue,
                                            FanoutExchange customerEventsDeadLetterExchange) {
        return BindingBuilder.bind(customerEventsDeadLetterQueue).to(customerEventsDeadLetterExchange);
    }

    @Bean
    Jackson2JsonMessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return buildJsonConverter(objectMapper);
    }

    /** The listener parameter type drives deserialization, never the producer's __TypeId__ header. */
    static Jackson2JsonMessageConverter buildJsonConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
