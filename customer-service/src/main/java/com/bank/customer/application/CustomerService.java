package com.bank.customer.application;

import com.bank.customer.application.command.CreateCustomerCommand;
import com.bank.customer.application.command.PatchCustomerCommand;
import com.bank.customer.application.command.UpdateCustomerCommand;
import com.bank.customer.domain.event.CustomerEvent;
import com.bank.customer.domain.event.CustomerEventType;
import com.bank.customer.domain.exception.CustomerNotFoundException;
import com.bank.customer.domain.exception.DuplicateCustomerException;
import com.bank.customer.domain.model.Customer;
import com.bank.customer.domain.port.CustomerEventPublisher;
import com.bank.customer.domain.port.CustomerRepository;
import com.bank.customer.domain.port.PasswordHasher;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository repository;
    private final PasswordHasher passwordHasher;
    private final CustomerEventPublisher eventPublisher;
    private final Clock clock;

    public CustomerService(CustomerRepository repository, PasswordHasher passwordHasher,
                           CustomerEventPublisher eventPublisher, Clock clock) {
        this.repository = repository;
        this.passwordHasher = passwordHasher;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Customer create(CreateCustomerCommand command) {
        if (repository.existsByClientId(command.clientId())) {
            throw new DuplicateCustomerException("Ya existe un cliente con ese clienteId");
        }
        if (repository.existsByIdentification(command.identification())) {
            throw new DuplicateCustomerException("Ya existe un cliente con esa identificacion");
        }
        Customer customer = Customer.create(command.name(), command.gender(), command.age(),
                command.identification(), command.address(), command.phone(), command.clientId(),
                passwordHasher.hash(command.password()));
        if (Boolean.FALSE.equals(command.active())) {
            customer.deactivate();
        }
        Customer saved = repository.save(customer);
        publish(CustomerEventType.CREATED, saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public Customer getById(Long id) {
        return repository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> getAll() {
        return repository.findAll();
    }

    public Customer update(Long id, UpdateCustomerCommand command) {
        Customer customer = getById(id);
        customer.update(command.name(), command.gender(), command.age(), command.address(),
                command.phone(), command.active());
        if (command.password() != null) {
            customer.changePassword(passwordHasher.hash(command.password()));
        }
        Customer saved = repository.save(customer);
        publish(CustomerEventType.UPDATED, saved);
        return saved;
    }

    public Customer patch(Long id, PatchCustomerCommand command) {
        Customer customer = getById(id);
        customer.update(
                command.name() != null ? command.name() : customer.getName(),
                command.gender() != null ? command.gender() : customer.getGender(),
                command.age() != null ? command.age() : customer.getAge(),
                command.address() != null ? command.address() : customer.getAddress(),
                command.phone() != null ? command.phone() : customer.getPhone(),
                customer.isActive());
        if (command.active() != null) {
            if (command.active()) {
                customer.activate();
            } else {
                customer.deactivate();
            }
        }
        if (command.password() != null) {
            customer.changePassword(passwordHasher.hash(command.password()));
        }
        Customer saved = repository.save(customer);
        publish(CustomerEventType.UPDATED, saved);
        return saved;
    }

    public void delete(Long id) {
        Customer customer = getById(id);
        repository.delete(customer);
        eventPublisher.publish(new CustomerEvent(CustomerEventType.DELETED, customer.getId(),
                customer.getClientId(), customer.getName(), false, Instant.now(clock)));
    }

    private void publish(CustomerEventType type, Customer customer) {
        eventPublisher.publish(new CustomerEvent(type, customer.getId(), customer.getClientId(),
                customer.getName(), customer.isActive(), Instant.now(clock)));
    }
}
