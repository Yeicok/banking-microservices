package com.bank.account.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerSnapshotJpaRepository extends JpaRepository<CustomerSnapshotEntity, String> {
}
