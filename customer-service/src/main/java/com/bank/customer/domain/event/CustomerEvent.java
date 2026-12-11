package com.bank.customer.domain.event;

import java.time.Instant;

public record CustomerEvent(CustomerEventType type, Long customerId, String clientId, String name,
                            boolean active, Instant occurredAt) {
}
