package com.bank.account.infrastructure.web.dto;

import com.bank.account.domain.model.Movement;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MovementResponse(Long id, LocalDateTime fecha, String tipoMovimiento, BigDecimal valor,
                               BigDecimal saldo, String numeroCuenta) {

    public static MovementResponse from(Movement m) {
        return new MovementResponse(m.getId(), m.getDate(), m.getType().label(), m.getValue(),
                m.getBalance(), m.getAccountNumber());
    }
}
