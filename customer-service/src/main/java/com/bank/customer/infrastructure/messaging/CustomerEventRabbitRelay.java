package com.bank.customer.infrastructure.messaging;

import com.bank.customer.domain.event.CustomerEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CustomerEventRabbitRelay {

    private static final Logger log = LoggerFactory.getLogger(CustomerEventRabbitRelay.class);

    private final RabbitTemplate rabbitTemplate;

    public CustomerEventRabbitRelay(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CustomerEvent event) {
        String routingKey = "customer." + event.type().name().toLowerCase();
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
        } catch (AmqpException e) {
            log.error("Failed to publish {} event for clientId={}", event.type(), event.clientId(), e);
        }
    }
}
