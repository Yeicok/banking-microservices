package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AccountRequest(
        @NotBlank @Size(max = 10) String numeroCuenta,
        @NotBlank @Pattern(regexp = "Ahorros|Corriente", message = "Debe ser Ahorros o Corriente") String tipoCuenta,
        @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal saldoInicial,
        Boolean estado,
        @NotBlank @Size(max = 30) String clienteId) {
}
