package com.bank.customer.domain.port;

import com.bank.customer.domain.event.CustomerEvent;

public interface CustomerEventPublisher {

    void publish(CustomerEvent event);
}
