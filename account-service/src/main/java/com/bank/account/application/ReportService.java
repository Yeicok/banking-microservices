package com.bank.account.application;

import com.bank.account.application.report.AccountStatement;
import com.bank.account.application.report.AccountSummary;
import com.bank.account.application.report.StatementLine;
import com.bank.account.domain.exception.CustomerNotFoundException;
import com.bank.account.domain.exception.DomainValidationException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.model.Movement;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import com.bank.account.domain.port.MovementRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final CustomerSnapshotRepository customers;
    private final AccountRepository accounts;
    private final MovementRepository movements;

    public ReportService(CustomerSnapshotRepository customers, AccountRepository accounts,
                         MovementRepository movements) {
        this.customers = customers;
        this.accounts = accounts;
        this.movements = movements;
    }

    public AccountStatement generate(String clientId, LocalDate from, LocalDate to) {
        CustomerSnapshot customer = customers.findByClientId(clientId)
                .orElseThrow(() -> new CustomerNotFoundException(clientId));
        if (from.isAfter(to)) {
            throw new DomainValidationException("Rango de fechas inválido");
        }
        List<Account> clientAccounts = accounts.findByClientId(clientId);
        if (clientAccounts.isEmpty()) {
            return new AccountStatement(clientId, customer.name(), from, to, List.of(), List.of());
        }
        Map<String, Account> byNumber = clientAccounts.stream()
                .collect(Collectors.toMap(Account::getNumber, Function.identity()));
        List<Movement> found = movements.findByAccountNumbersBetween(
                byNumber.keySet(), from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        List<StatementLine> lines = found.stream()
                .map(m -> toLine(m, byNumber.get(m.getAccountNumber()), customer.name()))
                .toList();
        List<AccountSummary> summaries = clientAccounts.stream()
                .map(a -> new AccountSummary(a.getNumber(), a.getType(), a.getInitialBalance(),
                        a.getAvailableBalance(), a.isActive()))
                .toList();
        return new AccountStatement(clientId, customer.name(), from, to, summaries, lines);
    }

    private StatementLine toLine(Movement m, Account account, String customerName) {
        return new StatementLine(m.getDate(), customerName, account.getNumber(), account.getType(),
                m.balanceBefore(), account.isActive(), m.getValue(), m.getBalance());
    }
}
