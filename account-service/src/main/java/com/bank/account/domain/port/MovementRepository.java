package com.bank.account.domain.port;

import com.bank.account.domain.model.Movement;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MovementRepository {

    Movement save(Movement movement);

    Optional<Movement> findById(Long id);

    List<Movement> findAll();

    List<Movement> findByAccountNumber(String number);

    /** Latest = max date, ties broken by max id. */
    Optional<Movement> findLatestByAccountNumber(String number);

    /** Dates in [from, toExclusive), ordered by date desc then id desc. */
    List<Movement> findByAccountNumbersBetween(Collection<String> numbers, LocalDateTime from,
                                               LocalDateTime toExclusive);
}
