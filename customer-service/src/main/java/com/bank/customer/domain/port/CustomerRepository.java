package com.bank.customer.domain.port;

import com.bank.customer.domain.model.Customer;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository {

    Customer save(Customer customer);

    Optional<Customer> findById(Long id);

    List<Customer> findAll();

    boolean existsByClientId(String clientId);

    boolean existsByIdentification(String identification);

    void delete(Customer customer);
}
