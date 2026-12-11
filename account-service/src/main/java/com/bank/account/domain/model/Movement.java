package com.bank.account.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Movement {

    private final Long id;
    private final String accountNumber;
    private final LocalDateTime date;
    private MovementType type;
    private BigDecimal value;
    private BigDecimal balance;

    private Movement(Long id, String accountNumber, LocalDateTime date, MovementType type,
                     BigDecimal value, BigDecimal balance) {
        this.id = id;
        this.accountNumber = accountNumber;
        this.date = date;
        this.type = type;
        this.value = scale(value);
        this.balance = scale(balance);
    }

    public static Movement create(String accountNumber, LocalDateTime date, BigDecimal value, BigDecimal balance) {
        BigDecimal scaled = scale(value);
        return new Movement(null, accountNumber, date, MovementType.of(scaled), scaled, balance);
    }

    public static Movement restore(Long id, String accountNumber, LocalDateTime date, MovementType type,
                                   BigDecimal value, BigDecimal balance) {
        return new Movement(id, accountNumber, date, type, value, balance);
    }

    public BigDecimal balanceBefore() {
        return balance.subtract(value);
    }

    void revise(BigDecimal newValue, BigDecimal newBalance) {
        BigDecimal scaled = scale(newValue);
        this.type = MovementType.of(scaled);
        this.value = scaled;
        this.balance = scale(newBalance);
    }

    private static BigDecimal scale(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public LocalDateTime getDate() { return date; }
    public MovementType getType() { return type; }
    public BigDecimal getValue() { return value; }
    public BigDecimal getBalance() { return balance; }
}
