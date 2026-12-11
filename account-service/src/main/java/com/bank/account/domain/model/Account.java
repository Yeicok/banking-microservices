package com.bank.account.domain.model;

import com.bank.account.domain.exception.BusinessRuleException;
import com.bank.account.domain.exception.DomainValidationException;
import com.bank.account.domain.exception.InsufficientBalanceException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public class Account {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d{6,10}$");

    private final Long id;
    private final String number;
    private AccountType type;
    private final BigDecimal initialBalance;
    private BigDecimal availableBalance;
    private boolean active;
    private final String clientId;

    private Account(Long id, String number, AccountType type, BigDecimal initialBalance,
                    BigDecimal availableBalance, boolean active, String clientId) {
        this.id = id;
        this.number = number;
        this.type = type;
        this.initialBalance = initialBalance;
        this.availableBalance = availableBalance;
        this.active = active;
        this.clientId = clientId;
    }

    public static Account open(String number, AccountType type, BigDecimal initialBalance, String clientId) {
        if (number == null || !NUMBER_PATTERN.matcher(number).matches()) {
            throw new DomainValidationException("El número de cuenta debe tener entre 6 y 10 dígitos");
        }
        if (type == null) {
            throw new DomainValidationException("El tipo de cuenta es obligatorio");
        }
        if (clientId == null || clientId.isBlank()) {
            throw new DomainValidationException("El cliente es obligatorio");
        }
        if (initialBalance == null || initialBalance.signum() < 0) {
            throw new DomainValidationException("El saldo inicial no puede ser negativo");
        }
        BigDecimal scaled = scale(initialBalance);
        return new Account(null, number, type, scaled, scaled, true, clientId);
    }

    public static Account restore(Long id, String number, AccountType type, BigDecimal initialBalance,
                                  BigDecimal availableBalance, boolean active, String clientId) {
        return new Account(id, number, type, scale(initialBalance), scale(availableBalance), active, clientId);
    }

    public Movement applyMovement(BigDecimal value, LocalDateTime at) {
        BigDecimal newBalance = computeBalance(availableBalance, value);
        availableBalance = newBalance;
        return Movement.create(number, at, value, newBalance);
    }

    public void reviseMovement(Movement latest, BigDecimal newValue) {
        if (!number.equals(latest.getAccountNumber())) {
            throw new DomainValidationException("El movimiento no pertenece a la cuenta");
        }
        BigDecimal newBalance = computeBalance(latest.balanceBefore(), newValue);
        latest.revise(newValue, newBalance);
        availableBalance = newBalance;
    }

    private BigDecimal computeBalance(BigDecimal base, BigDecimal value) {
        if (!active) {
            throw new BusinessRuleException("Cuenta inactiva");
        }
        if (value == null) {
            throw new DomainValidationException("El valor del movimiento es obligatorio");
        }
        BigDecimal scaled = scale(value);
        if (scaled.signum() == 0) {
            throw new DomainValidationException("El valor del movimiento no puede ser cero");
        }
        BigDecimal result = base.add(scaled);
        if (result.signum() < 0) {
            throw new InsufficientBalanceException();
        }
        return result;
    }

    public void changeType(AccountType newType) {
        if (newType == null) {
            throw new DomainValidationException("El tipo de cuenta es obligatorio");
        }
        this.type = newType;
    }

    public void activate() { this.active = true; }

    public void deactivate() { this.active = false; }

    private static BigDecimal scale(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public String getNumber() { return number; }
    public AccountType getType() { return type; }
    public BigDecimal getInitialBalance() { return initialBalance; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public boolean isActive() { return active; }
    public String getClientId() { return clientId; }
}
