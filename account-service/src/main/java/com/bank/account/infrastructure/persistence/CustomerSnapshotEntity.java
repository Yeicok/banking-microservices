package com.bank.account.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customer_snapshot")
public class CustomerSnapshotEntity {

    @Id
    @Column(name = "client_id", nullable = false, length = 30)
    private String clientId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerSnapshotEntity() {
    }

    public CustomerSnapshotEntity(String clientId, String name, boolean active, Instant updatedAt) {
        this.clientId = clientId;
        this.name = name;
        this.active = active;
        this.updatedAt = updatedAt;
    }

    public String getClientId() { return clientId; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public Instant getUpdatedAt() { return updatedAt; }
}
