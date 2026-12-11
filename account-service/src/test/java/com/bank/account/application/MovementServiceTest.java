package com.bank.account.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.account.domain.exception.AccountNotFoundException;
import com.bank.account.domain.exception.InsufficientBalanceException;
import com.bank.account.domain.exception.MovementNotEditableException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.AccountType;
import com.bank.account.domain.model.Movement;
import com.bank.account.domain.model.MovementType;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.MovementRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovementServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 11, 10, 0);

    @Mock AccountRepository accounts;
    @Mock MovementRepository movements;

    MovementService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new MovementService(accounts, movements, clock);
    }

    private Account account() {
        return Account.restore(1L, "478758", AccountType.SAVINGS, new BigDecimal("2000"),
                new BigDecimal("2000"), true, "jlema");
    }

    @Test
    void register_withdrawal_updatesBalanceAndPersists() {
        when(accounts.findByNumberForUpdate("478758")).thenReturn(Optional.of(account()));
        when(movements.save(any(Movement.class))).thenAnswer(i -> i.getArgument(0));

        Movement result = service.register("478758", new BigDecimal("-575"));

        assertThat(result.getBalance()).isEqualByComparingTo("1425.00");
        assertThat(result.getType()).isEqualTo(MovementType.WITHDRAWAL);
        assertThat(result.getDate()).isEqualTo(NOW);
        ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
        verify(accounts).save(saved.capture());
        assertThat(saved.getValue().getAvailableBalance()).isEqualByComparingTo("1425.00");
        verify(movements).save(any(Movement.class));
    }

    @Test
    void register_unknownAccount_throwsNotFound() {
        when(accounts.findByNumberForUpdate("000000")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register("000000", new BigDecimal("10")))
                .isInstanceOf(AccountNotFoundException.class);
        verify(movements, never()).save(any());
    }

    @Test
    void register_overdraft_throwsAndPersistsNothing() {
        when(accounts.findByNumberForUpdate("478758")).thenReturn(Optional.of(account()));

        assertThatThrownBy(() -> service.register("478758", new BigDecimal("-2500")))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Saldo no disponible");
        verify(accounts, never()).save(any());
        verify(movements, never()).save(any());
    }

    @Test
    void update_notLatest_throwsNotEditable() {
        Movement old = Movement.restore(5L, "478758", NOW.minusDays(1), MovementType.WITHDRAWAL,
                new BigDecimal("-100"), new BigDecimal("1900"));
        Movement latest = Movement.restore(6L, "478758", NOW, MovementType.WITHDRAWAL,
                new BigDecimal("-475"), new BigDecimal("1425"));
        when(movements.findById(5L)).thenReturn(Optional.of(old));
        when(accounts.findByNumberForUpdate("478758")).thenReturn(Optional.of(account()));
        when(movements.findLatestByAccountNumber("478758")).thenReturn(Optional.of(latest));

        assertThatThrownBy(() -> service.update(5L, new BigDecimal("-50")))
                .isInstanceOf(MovementNotEditableException.class);
        verify(movements, never()).save(any());
        verify(accounts, never()).save(any());
    }

    @Test
    void update_latest_recomputesBalanceFromBalanceBefore() {
        Movement latest = Movement.restore(6L, "478758", NOW, MovementType.WITHDRAWAL,
                new BigDecimal("-475"), new BigDecimal("1425"));
        Account acc = Account.restore(1L, "478758", AccountType.SAVINGS, new BigDecimal("2000"),
                new BigDecimal("1425"), true, "jlema");
        when(movements.findById(6L)).thenReturn(Optional.of(latest));
        when(accounts.findByNumberForUpdate("478758")).thenReturn(Optional.of(acc));
        when(movements.findLatestByAccountNumber("478758")).thenReturn(Optional.of(latest));
        when(movements.save(any(Movement.class))).thenAnswer(i -> i.getArgument(0));

        Movement result = service.update(6L, new BigDecimal("-100"));

        assertThat(result.getBalance()).isEqualByComparingTo("1800.00");
        verify(accounts).save(acc);
    }
}
