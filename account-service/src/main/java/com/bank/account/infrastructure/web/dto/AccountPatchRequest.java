package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.Pattern;

public record AccountPatchRequest(
        @Pattern(regexp = "Ahorros|Corriente", message = "Debe ser Ahorros o Corriente") String tipoCuenta,
        Boolean estado) {
}
