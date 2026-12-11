package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record MovementRequest(@NotBlank @Size(max = 10) String numeroCuenta,
        @NotNull @Digits(integer = 13, fraction = 2) BigDecimal valor) {
}
