package com.bank.account.domain.exception;

public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(String number) {
        super("Cuenta no encontrada");
    }
}
