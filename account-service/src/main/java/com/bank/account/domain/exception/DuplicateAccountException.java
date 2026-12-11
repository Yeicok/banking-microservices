package com.bank.account.domain.exception;

public class DuplicateAccountException extends RuntimeException {

    public DuplicateAccountException(String number) {
        super("La cuenta ya existe");
    }
}
