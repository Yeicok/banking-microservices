package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record MovementUpdateRequest(@NotNull @Digits(integer = 13, fraction = 2) BigDecimal valor) {
}
