package com.bank.customer.infrastructure.persistence;

import com.bank.customer.domain.model.Customer;
import com.bank.customer.domain.port.CustomerRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class CustomerPersistenceAdapter implements CustomerRepository {

    private final CustomerJpaRepository jpa;

    public CustomerPersistenceAdapter(CustomerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Customer save(Customer customer) {
        return CustomerEntityMapper.toDomain(jpa.save(CustomerEntityMapper.toEntity(customer)));
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return jpa.findById(id).map(CustomerEntityMapper::toDomain);
    }

    @Override
    public List<Customer> findAll() {
        return jpa.findAll().stream().map(CustomerEntityMapper::toDomain).toList();
    }

    @Override
    public boolean existsByClientId(String clientId) {
        return jpa.existsByClientId(clientId);
    }

    @Override
    public boolean existsByIdentification(String identification) {
        return jpa.existsByIdentification(identification);
    }

    @Override
    public void delete(Customer customer) {
        jpa.deleteById(customer.getId());
    }
}
