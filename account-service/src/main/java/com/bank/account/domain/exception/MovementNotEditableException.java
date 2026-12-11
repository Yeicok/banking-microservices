package com.bank.account.domain.exception;

public class MovementNotEditableException extends RuntimeException {

    public MovementNotEditableException() {
        super("Solo se puede modificar el último movimiento de la cuenta");
    }
}
