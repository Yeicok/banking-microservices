package com.bank.account.application.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CustomerEvent(String type, Long customerId, String clientId, String name,
                            boolean active, Instant occurredAt) {
}
