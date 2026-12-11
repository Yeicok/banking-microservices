package com.bank.account.domain.model;

import com.bank.account.domain.exception.DomainValidationException;
import java.math.BigDecimal;

public enum MovementType {
    DEPOSIT("Deposito"),
    WITHDRAWAL("Retiro");

    private final String label;

    MovementType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static MovementType of(BigDecimal value) {
        int sign = value.signum();
        if (sign == 0) {
            throw new DomainValidationException("El valor del movimiento no puede ser cero");
        }
        return sign > 0 ? DEPOSIT : WITHDRAWAL;
    }
}
