package com.bank.account.application;

import com.bank.account.application.command.CreateAccountCommand;
import com.bank.account.application.command.UpdateAccountCommand;
import com.bank.account.domain.exception.AccountNotFoundException;
import com.bank.account.domain.exception.BusinessRuleException;
import com.bank.account.domain.exception.CustomerNotFoundException;
import com.bank.account.domain.exception.DuplicateAccountException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.CustomerSnapshot;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.CustomerSnapshotRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService {

    private final AccountRepository accounts;
    private final CustomerSnapshotRepository snapshots;

    public AccountService(AccountRepository accounts, CustomerSnapshotRepository snapshots) {
        this.accounts = accounts;
        this.snapshots = snapshots;
    }

    public Account create(CreateAccountCommand command) {
        CustomerSnapshot customer = snapshots.findByClientId(command.clientId())
                .orElseThrow(() -> new CustomerNotFoundException(command.clientId()));
        if (!customer.active()) {
            throw new BusinessRuleException("Cliente inactivo");
        }
        if (accounts.existsByNumber(command.number())) {
            throw new DuplicateAccountException(command.number());
        }
        Account account = Account.open(command.number(), command.type(), command.initialBalance(),
                command.clientId());
        if (Boolean.FALSE.equals(command.active())) {
            account.deactivate();
        }
        return accounts.save(account);
    }

    @Transactional(readOnly = true)
    public Account getByNumber(String number) {
        return accounts.findByNumber(number).orElseThrow(() -> new AccountNotFoundException(number));
    }

    @Transactional(readOnly = true)
    public List<Account> getAll(String clientIdOrNull) {
        if (clientIdOrNull == null || clientIdOrNull.isBlank()) {
            return accounts.findAll();
        }
        return accounts.findByClientId(clientIdOrNull);
    }

    public Account update(String number, UpdateAccountCommand command) {
        Account account = getByNumber(number);
        if (command.type() != null) {
            account.changeType(command.type());
        }
        if (command.active() != null) {
            if (command.active()) {
                account.activate();
            } else {
                account.deactivate();
            }
        }
        return accounts.save(account);
    }
}
