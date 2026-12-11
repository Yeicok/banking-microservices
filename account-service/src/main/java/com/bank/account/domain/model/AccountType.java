package com.bank.account.domain.model;

import com.bank.account.domain.exception.DomainValidationException;

public enum AccountType {
    SAVINGS("Ahorros"),
    CHECKING("Corriente");

    private final String label;

    AccountType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static AccountType fromLabel(String label) {
        for (AccountType type : values()) {
            if (type.label.equalsIgnoreCase(label)) {
                return type;
            }
        }
        throw new DomainValidationException("Tipo de cuenta inválido");
    }
}
