package com.bank.account.domain.model;

import java.time.Instant;

public record CustomerSnapshot(String clientId, String name, boolean active, Instant updatedAt) {
}
