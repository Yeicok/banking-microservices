package com.bank.customer.infrastructure.messaging;

import com.bank.customer.domain.event.CustomerEvent;
import com.bank.customer.domain.port.CustomerEventPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publishes in-process; {@link CustomerEventRabbitRelay} forwards to RabbitMQ after commit. */
@Component
public class SpringCustomerEventPublisher implements CustomerEventPublisher {

    private final ApplicationEventPublisher publisher;

    public SpringCustomerEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(CustomerEvent event) {
        publisher.publishEvent(event);
    }
}
