package com.bank.account.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.account.application.command.CreateAccountCommand;
import com.bank.account.application.command.UpdateAccountCommand;
import com.bank.account.domain.exception.BusinessRuleException;
import com.bank.account.domain.exception.CustomerNotFoundException;
import com.bank.account.domain.exception.DuplicateAccountException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.AccountType;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock AccountRepository accounts;
    @Mock CustomerSnapshotRepository snapshots;

    AccountService service;

    @BeforeEach
    void setUp() {
        service = new AccountService(accounts, snapshots);
    }

    private CreateAccountCommand command(String clientId) {
        return new CreateAccountCommand("585545", AccountType.CHECKING, new BigDecimal("1000"), null, clientId);
    }

    private CustomerSnapshot snapshot(String clientId, boolean active) {
        return new CustomerSnapshot(clientId, "Jose Lema", active, Instant.parse("2026-12-11T10:00:00Z"));
    }

    @Test
    void create_unknownCustomer_throwsCustomerNotFound() {
        when(snapshots.findByClientId("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(command("ghost")))
                .isInstanceOf(CustomerNotFoundException.class);
        verify(accounts, never()).save(any());
    }

    @Test
    void create_inactiveCustomer_throwsBusinessRule() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.of(snapshot("jlema", false)));

        assertThatThrownBy(() -> service.create(command("jlema")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cliente inactivo");
        verify(accounts, never()).save(any());
    }

    @Test
    void create_duplicateNumber_throwsDuplicate() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.of(snapshot("jlema", true)));
        when(accounts.existsByNumber("585545")).thenReturn(true);

        assertThatThrownBy(() -> service.create(command("jlema")))
                .isInstanceOf(DuplicateAccountException.class);
        verify(accounts, never()).save(any());
    }

    @Test
    void create_ok_setsAvailableEqualsInitial() {
        when(snapshots.findByClientId("jlema")).thenReturn(Optional.of(snapshot("jlema", true)));
        when(accounts.existsByNumber("585545")).thenReturn(false);
        when(accounts.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account created = service.create(command("jlema"));

        assertThat(created.getAvailableBalance()).isEqualByComparingTo("1000.00");
        assertThat(created.getInitialBalance()).isEqualByComparingTo("1000.00");
        assertThat(created.isActive()).isTrue();
    }

    @Test
    void update_onlyChangesProvidedFields() {
        Account existing = Account.restore(1L, "585545", AccountType.CHECKING, new BigDecimal("1000"),
                new BigDecimal("1000"), true, "jlema");
        when(accounts.findByNumber("585545")).thenReturn(Optional.of(existing));
        when(accounts.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account updated = service.update("585545", new UpdateAccountCommand(null, false));

        assertThat(updated.getType()).isEqualTo(AccountType.CHECKING);
        assertThat(updated.isActive()).isFalse();
    }
}
