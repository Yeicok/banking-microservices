package com.bank.account.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bank.account.application.report.AccountStatement;
import com.bank.account.application.report.StatementLine;
import com.bank.account.domain.exception.CustomerNotFoundException;
import com.bank.account.domain.exception.DomainValidationException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.AccountType;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.model.Movement;
import com.bank.account.domain.model.MovementType;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import com.bank.account.domain.port.MovementRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2022, 2, 1);
    private static final LocalDate TO = LocalDate.of(2022, 2, 10);

    @Mock CustomerSnapshotRepository customers;
    @Mock AccountRepository accounts;
    @Mock MovementRepository movements;

    ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(customers, accounts, movements);
    }

    private void givenCustomer() {
        when(customers.findByClientId("mmontalvo"))
                .thenReturn(Optional.of(new CustomerSnapshot("mmontalvo", "Marianela Montalvo", true, Instant.now())));
    }

    @Test
    @SuppressWarnings("unchecked")
    void generate_marianelaFixture_buildsLinesAndIncludesEndDay() {
        givenCustomer();
        when(accounts.findByClientId("mmontalvo")).thenReturn(List.of(
                Account.restore(1L, "225487", AccountType.CHECKING, new BigDecimal("100"), new BigDecimal("700"), true, "mmontalvo"),
                Account.restore(2L, "496825", AccountType.SAVINGS, new BigDecimal("540"), new BigDecimal("0"), true, "mmontalvo")));
        when(movements.findByAccountNumbersBetween(any(Collection.class), any(), any())).thenReturn(List.of(
                Movement.restore(2L, "225487", LocalDateTime.of(2022, 2, 10, 10, 0), MovementType.DEPOSIT,
                        new BigDecimal("600"), new BigDecimal("700")),
                Movement.restore(1L, "496825", LocalDateTime.of(2022, 2, 8, 9, 0), MovementType.WITHDRAWAL,
                        new BigDecimal("-540"), new BigDecimal("0"))));

        AccountStatement statement = service.generate("mmontalvo", FROM, TO);

        assertThat(statement.customerName()).isEqualTo("Marianela Montalvo");
        assertThat(statement.accounts()).hasSize(2);
        assertThat(statement.lines()).hasSize(2);
        StatementLine first = statement.lines().get(0);
        assertThat(first.accountNumber()).isEqualTo("225487");
        assertThat(first.balanceBefore()).isEqualByComparingTo("100.00");
        assertThat(first.value()).isEqualByComparingTo("600.00");
        assertThat(first.balanceAfter()).isEqualByComparingTo("700.00");
        StatementLine second = statement.lines().get(1);
        assertThat(second.accountNumber()).isEqualTo("496825");
        assertThat(second.balanceBefore()).isEqualByComparingTo("540.00");
        assertThat(second.value()).isEqualByComparingTo("-540.00");
        assertThat(second.balanceAfter()).isEqualByComparingTo("0.00");

        ArgumentCaptor<LocalDateTime> fromCap = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> toCap = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(movements).findByAccountNumbersBetween(any(Collection.class), fromCap.capture(), toCap.capture());
        assertThat(fromCap.getValue()).isEqualTo(LocalDateTime.of(2022, 2, 1, 0, 0));
        assertThat(toCap.getValue()).isEqualTo(LocalDateTime.of(2022, 2, 11, 0, 0));
    }

    @Test
    void generate_invertedRange_throws() {
        givenCustomer();

        assertThatThrownBy(() -> service.generate("mmontalvo", TO, FROM))
                .isInstanceOf(DomainValidationException.class)
                .hasMessage("Rango de fechas inválido");
    }

    @Test
    void generate_unknownClient_throws() {
        when(customers.findByClientId("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.generate("nobody", FROM, TO))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void generate_clientWithoutAccounts_returnsEmptyLists() {
        givenCustomer();
        when(accounts.findByClientId("mmontalvo")).thenReturn(List.of());

        AccountStatement statement = service.generate("mmontalvo", FROM, TO);

        assertThat(statement.accounts()).isEmpty();
        assertThat(statement.lines()).isEmpty();
        verify(movements, never()).findByAccountNumbersBetween(any(), any(), any());
    }
}
