package com.bank.account.infrastructure.persistence;

import com.bank.account.domain.exception.AccountNotFoundException;
import com.bank.account.domain.model.Movement;
import com.bank.account.domain.port.MovementRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class MovementPersistenceAdapter implements MovementRepository {

    private final MovementJpaRepository jpa;
    private final AccountJpaRepository accounts;

    MovementPersistenceAdapter(MovementJpaRepository jpa, AccountJpaRepository accounts) {
        this.jpa = jpa;
        this.accounts = accounts;
    }

    @Override
    public Movement save(Movement movement) {
        MovementEntity entity;
        if (movement.getId() == null) {
            AccountEntity account = accounts.findByNumber(movement.getAccountNumber())
                    .orElseThrow(() -> new AccountNotFoundException(movement.getAccountNumber()));
            entity = new MovementEntity(null, account, movement.getDate(), movement.getType(),
                    movement.getValue(), movement.getBalance());
        } else {
            entity = jpa.findWithAccountById(movement.getId()).orElseThrow();
            entity.setMovementType(movement.getType());
            entity.setAmount(movement.getValue());
            entity.setBalance(movement.getBalance());
        }
        return toDomain(jpa.save(entity));
    }

    @Override
    public Optional<Movement> findById(Long id) {
        return jpa.findWithAccountById(id).map(MovementPersistenceAdapter::toDomain);
    }

    @Override
    public List<Movement> findAll() {
        return jpa.findAllWithAccount().stream().map(MovementPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<Movement> findByAccountNumber(String number) {
        return jpa.findByAccountNumber(number).stream().map(MovementPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<Movement> findLatestByAccountNumber(String number) {
        return jpa.findFirstByAccountNumberOrderByMovementDateDescIdDesc(number)
                .map(MovementPersistenceAdapter::toDomain);
    }

    @Override
    public List<Movement> findByAccountNumbersBetween(Collection<String> numbers, LocalDateTime from,
                                                      LocalDateTime toExclusive) {
        if (numbers.isEmpty()) {
            return List.of();
        }
        return jpa.findByAccountNumbersBetween(numbers, from, toExclusive).stream()
                .map(MovementPersistenceAdapter::toDomain).toList();
    }

    private static Movement toDomain(MovementEntity e) {
        return Movement.restore(e.getId(), e.getAccount().getNumber(), e.getMovementDate(),
                e.getMovementType(), e.getAmount(), e.getBalance());
    }
}
