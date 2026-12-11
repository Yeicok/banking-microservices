package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AccountUpdateRequest(
        @NotNull @Pattern(regexp = "Ahorros|Corriente", message = "Debe ser Ahorros o Corriente") String tipoCuenta,
        @NotNull Boolean estado) {
}
