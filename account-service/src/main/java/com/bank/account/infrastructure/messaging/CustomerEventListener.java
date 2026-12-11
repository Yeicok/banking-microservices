package com.bank.account.infrastructure.messaging;

import com.bank.account.application.CustomerSnapshotService;
import com.bank.account.application.event.CustomerEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
class CustomerEventListener {

    private final CustomerSnapshotService service;

    CustomerEventListener(CustomerSnapshotService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitConfig.QUEUE)
    void on(CustomerEvent event) {
        service.handle(event);
    }
}
