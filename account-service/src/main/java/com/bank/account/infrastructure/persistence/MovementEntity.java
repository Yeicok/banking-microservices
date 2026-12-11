package com.bank.account.infrastructure.persistence;

import com.bank.account.domain.model.MovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "movement")
public class MovementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private AccountEntity account;

    @Column(name = "movement_date", nullable = false)
    private LocalDateTime movementDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private MovementType movementType;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    protected MovementEntity() {
    }

    public MovementEntity(Long id, AccountEntity account, LocalDateTime movementDate, MovementType movementType,
                          BigDecimal amount, BigDecimal balance) {
        this.id = id;
        this.account = account;
        this.movementDate = movementDate;
        this.movementType = movementType;
        this.amount = amount;
        this.balance = balance;
    }

    public Long getId() { return id; }
    public AccountEntity getAccount() { return account; }
    public LocalDateTime getMovementDate() { return movementDate; }
    public MovementType getMovementType() { return movementType; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalance() { return balance; }

    public void setMovementType(MovementType movementType) { this.movementType = movementType; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}
