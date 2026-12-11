package com.bank.account.infrastructure.persistence;

import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class CustomerSnapshotPersistenceAdapter implements CustomerSnapshotRepository {

    private final CustomerSnapshotJpaRepository jpa;

    CustomerSnapshotPersistenceAdapter(CustomerSnapshotJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public CustomerSnapshot save(CustomerSnapshot s) {
        return toDomain(jpa.save(new CustomerSnapshotEntity(s.clientId(), s.name(), s.active(), s.updatedAt())));
    }

    @Override
    public Optional<CustomerSnapshot> findByClientId(String clientId) {
        return jpa.findById(clientId).map(CustomerSnapshotPersistenceAdapter::toDomain);
    }

    private static CustomerSnapshot toDomain(CustomerSnapshotEntity e) {
        return new CustomerSnapshot(e.getClientId(), e.getName(), e.isActive(), e.getUpdatedAt());
    }
}
