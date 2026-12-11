package com.bank.account.infrastructure.persistence;

import com.bank.account.domain.model.Account;
import com.bank.account.domain.port.AccountRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class AccountPersistenceAdapter implements AccountRepository {

    private final AccountJpaRepository jpa;

    AccountPersistenceAdapter(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Account save(Account account) {
        AccountEntity entity = account.getId() == null
                ? new AccountEntity(null, account.getNumber(), account.getType(), account.getInitialBalance(),
                        account.getAvailableBalance(), account.isActive(), account.getClientId())
                : jpa.findById(account.getId()).orElseThrow();
        // Immutable fields (number, initial balance, client) are never copied onto an existing row.
        entity.setAccountType(account.getType());
        entity.setAvailableBalance(account.getAvailableBalance());
        entity.setActive(account.isActive());
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Account> findByNumber(String number) {
        return jpa.findByNumber(number).map(AccountPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<Account> findByNumberForUpdate(String number) {
        return jpa.findByNumberForUpdate(number).map(AccountPersistenceAdapter::toDomain);
    }

    @Override
    public List<Account> findAll() {
        return jpa.findAll().stream().map(AccountPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Account> findByClientId(String clientId) {
        return jpa.findByClientId(clientId).stream().map(AccountPersistenceAdapter::toDomain).toList();
    }

    @Override
    public boolean existsByNumber(String number) {
        return jpa.existsByNumber(number);
    }

    /** Must run inside a transaction (the underlying query is a bulk update). */
    @Override
    public void deactivateAllByClientId(String clientId) {
        jpa.deactivateAllByClientId(clientId);
    }

    private static Account toDomain(AccountEntity e) {
        return Account.restore(e.getId(), e.getNumber(), e.getAccountType(), e.getInitialBalance(),
                e.getAvailableBalance(), e.isActive(), e.getClientId());
    }
}
