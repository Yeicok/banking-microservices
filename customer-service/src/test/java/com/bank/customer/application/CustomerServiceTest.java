package com.bank.customer.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.bank.customer.application.command.CreateCustomerCommand;
import com.bank.customer.application.command.PatchCustomerCommand;
import com.bank.customer.application.command.UpdateCustomerCommand;
import com.bank.customer.domain.event.CustomerEvent;
import com.bank.customer.domain.event.CustomerEventType;
import com.bank.customer.domain.exception.CustomerNotFoundException;
import com.bank.customer.domain.exception.DuplicateCustomerException;
import com.bank.customer.domain.model.Customer;
import com.bank.customer.domain.model.Gender;
import com.bank.customer.domain.port.CustomerEventPublisher;
import com.bank.customer.domain.port.CustomerRepository;
import com.bank.customer.domain.port.PasswordHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    CustomerRepository repository;
    @Mock
    PasswordHasher hasher;
    @Mock
    CustomerEventPublisher publisher;

    CustomerService service;

    @BeforeEach
    void setUp() {
        service = new CustomerService(repository, hasher, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private CreateCustomerCommand createCommand() {
        return new CreateCustomerCommand("Jose Lema", Gender.MALE, 35, "1234567890",
                "Otavalo sn y principal", "098254785", "jlema", "1234", null);
    }

    private Customer existing() {
        return Customer.restore(1L, "Jose Lema", Gender.MALE, 35, "1234567890",
                "Otavalo sn y principal", "098254785", "jlema", "OLDHASH", true);
    }

    @Test
    void create_hashesPasswordAndPublishesCreated() {
        when(hasher.hash("1234")).thenReturn("HASH");
        when(repository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer created = service.create(createCommand());

        assertThat(created.getPasswordHash()).isEqualTo("HASH");
        ArgumentCaptor<CustomerEvent> captor = ArgumentCaptor.forClass(CustomerEvent.class);
        verify(publisher).publish(captor.capture());
        CustomerEvent event = captor.getValue();
        assertThat(event.type()).isEqualTo(CustomerEventType.CREATED);
        assertThat(event.clientId()).isEqualTo("jlema");
        assertThat(event.active()).isTrue();
        assertThat(event.occurredAt()).isEqualTo(NOW);
    }

    @Test
    void create_rejectsDuplicateClientId() {
        when(repository.existsByClientId("jlema")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createCommand()))
                .isInstanceOf(DuplicateCustomerException.class);
        verifyNoInteractions(publisher);
        verify(repository, never()).save(any());
    }

    @Test
    void create_rejectsDuplicateIdentification() {
        when(repository.existsByIdentification("1234567890")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createCommand()))
                .isInstanceOf(DuplicateCustomerException.class);
        verifyNoInteractions(publisher);
        verify(repository, never()).save(any());
    }

    @Test
    void getById_unknown_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessage("Cliente no encontrado");
    }

    @Test
    void patch_onlyChangesProvidedFields() {
        when(repository.findById(1L)).thenReturn(Optional.of(existing()));
        when(repository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer patched = service.patch(1L,
                new PatchCustomerCommand(null, null, null, null, null, null, false));

        assertThat(patched.getAddress()).isEqualTo("Otavalo sn y principal");
        assertThat(patched.getName()).isEqualTo("Jose Lema");
        assertThat(patched.isActive()).isFalse();
        verifyNoInteractions(hasher);
        ArgumentCaptor<CustomerEvent> captor = ArgumentCaptor.forClass(CustomerEvent.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(CustomerEventType.UPDATED);
        assertThat(captor.getValue().active()).isFalse();
    }

    @Test
    void update_withoutPassword_keepsHash() {
        when(repository.findById(1L)).thenReturn(Optional.of(existing()));
        when(repository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer updated = service.update(1L, new UpdateCustomerCommand(
                "Jose L", Gender.MALE, 36, "Otra direccion", "098254785", null, true));

        assertThat(updated.getPasswordHash()).isEqualTo("OLDHASH");
        assertThat(updated.getName()).isEqualTo("Jose L");
        verifyNoInteractions(hasher);
    }

    @Test
    void delete_publishesDeleted() {
        Customer customer = existing();
        when(repository.findById(1L)).thenReturn(Optional.of(customer));

        service.delete(1L);

        verify(repository).delete(customer);
        ArgumentCaptor<CustomerEvent> captor = ArgumentCaptor.forClass(CustomerEvent.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(CustomerEventType.DELETED);
        assertThat(captor.getValue().clientId()).isEqualTo("jlema");
        assertThat(captor.getValue().active()).isFalse();
    }
}
