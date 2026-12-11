package com.bank.customer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, Long> {

    boolean existsByClientId(String clientId);

    boolean existsByIdentification(String identification);
}
