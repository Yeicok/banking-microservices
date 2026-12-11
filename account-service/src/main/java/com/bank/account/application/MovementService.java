package com.bank.account.application;

import com.bank.account.domain.exception.AccountNotFoundException;
import com.bank.account.domain.exception.MovementNotEditableException;
import com.bank.account.domain.exception.MovementNotFoundException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.Movement;
import com.bank.account.domain.port.AccountRepository;
import com.bank.account.domain.port.MovementRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MovementService {

    private final AccountRepository accounts;
    private final MovementRepository movements;
    private final Clock clock;

    public MovementService(AccountRepository accounts, MovementRepository movements, Clock clock) {
        this.accounts = accounts;
        this.movements = movements;
        this.clock = clock;
    }

    public Movement register(String accountNumber, BigDecimal value) {
        Account account = accounts.findByNumberForUpdate(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
        Movement movement = account.applyMovement(value, LocalDateTime.now(clock));
        Movement saved = movements.save(movement);
        accounts.save(account);
        return saved;
    }

    @Transactional(readOnly = true)
    public Movement getById(Long id) {
        return movements.findById(id).orElseThrow(() -> new MovementNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Movement> getAll(String accountNumber) {
        return accountNumber == null || accountNumber.isBlank()
                ? movements.findAll()
                : movements.findByAccountNumber(accountNumber);
    }

    public Movement update(Long id, BigDecimal newValue) {
        Movement movement = movements.findById(id).orElseThrow(() -> new MovementNotFoundException(id));
        String number = movement.getAccountNumber();
        Account account = accounts.findByNumberForUpdate(number)
                .orElseThrow(() -> new AccountNotFoundException(number));
        Movement latest = movements.findLatestByAccountNumber(number)
                .orElseThrow(() -> new MovementNotFoundException(id));
        if (!latest.getId().equals(movement.getId())) {
            throw new MovementNotEditableException();
        }
        account.reviseMovement(latest, newValue);
        Movement saved = movements.save(latest);
        accounts.save(account);
        return saved;
    }
}
