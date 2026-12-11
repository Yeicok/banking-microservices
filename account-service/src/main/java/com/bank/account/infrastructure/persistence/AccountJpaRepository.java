package com.bank.account.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AccountJpaRepository extends JpaRepository<AccountEntity, Long> {

    Optional<AccountEntity> findByNumber(String number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AccountEntity a where a.number = :number")
    Optional<AccountEntity> findByNumberForUpdate(@Param("number") String number);

    List<AccountEntity> findByClientId(String clientId);

    boolean existsByNumber(String number);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update versioned AccountEntity a set a.active = false where a.clientId = :clientId")
    int deactivateAllByClientId(@Param("clientId") String clientId);
}
