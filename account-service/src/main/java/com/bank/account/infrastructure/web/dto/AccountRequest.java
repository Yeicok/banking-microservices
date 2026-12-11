package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank String numeroCuenta,
        @NotBlank @Pattern(regexp = "Ahorros|Corriente", message = "Debe ser Ahorros o Corriente") String tipoCuenta,
        @NotNull @PositiveOrZero BigDecimal saldoInicial,
        Boolean estado,
        @NotBlank String clienteId) {
}
