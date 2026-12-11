package com.bank.account.domain.port;

import com.bank.account.domain.model.Account;
import java.util.List;
import java.util.Optional;

public interface AccountRepository {

    Account save(Account account);

    Optional<Account> findByNumber(String number);

    Optional<Account> findByNumberForUpdate(String number);

    List<Account> findAll();

    List<Account> findByClientId(String clientId);

    boolean existsByNumber(String number);

    void deactivateAllByClientId(String clientId);
}
