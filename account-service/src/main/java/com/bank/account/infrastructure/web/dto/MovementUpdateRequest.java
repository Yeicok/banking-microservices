package com.bank.account.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record MovementUpdateRequest(@NotNull BigDecimal valor) {
}
