package com.bank.account.domain.exception;

public class CustomerNotFoundException extends RuntimeException {

    public CustomerNotFoundException(String clientId) {
        super("Cliente no encontrado");
    }
}
