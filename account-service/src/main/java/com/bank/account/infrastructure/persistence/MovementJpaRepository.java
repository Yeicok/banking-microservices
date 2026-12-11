package com.bank.account.infrastructure.persistence;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface MovementJpaRepository extends JpaRepository<MovementEntity, Long> {

    @Query("select m from MovementEntity m join fetch m.account where m.id = :id")
    Optional<MovementEntity> findWithAccountById(@Param("id") Long id);

    @Query("select m from MovementEntity m join fetch m.account order by m.movementDate desc, m.id desc")
    List<MovementEntity> findAllWithAccount();

    @Query("select m from MovementEntity m join fetch m.account a where a.number = :number "
            + "order by m.movementDate desc, m.id desc")
    List<MovementEntity> findByAccountNumber(@Param("number") String number);

    Optional<MovementEntity> findFirstByAccountNumberOrderByMovementDateDescIdDesc(String number);

    @Query("select m from MovementEntity m join fetch m.account a where a.number in :numbers "
            + "and m.movementDate >= :from and m.movementDate < :to "
            + "order by m.movementDate desc, m.id desc")
    List<MovementEntity> findByAccountNumbersBetween(@Param("numbers") Collection<String> numbers,
                                                     @Param("from") LocalDateTime from,
                                                     @Param("to") LocalDateTime to);
}
