package com.bank.account.infrastructure.web.dto;

import java.math.BigDecimal;

public record AccountResponse(String numeroCuenta, String tipoCuenta, BigDecimal saldoInicial,
                              BigDecimal saldoDisponible, Boolean estado, String clienteId) {
}
