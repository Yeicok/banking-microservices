package com.bank.account.infrastructure.web.dto;

import com.bank.account.application.report.AccountStatement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReportResponse(String clienteId, String cliente, LocalDate fechaInicio, LocalDate fechaFin,
                             List<AccountSummaryResponse> cuentas, List<StatementRowResponse> movimientos) {

    public record AccountSummaryResponse(String numeroCuenta, String tipo, BigDecimal saldoInicial,
                                         BigDecimal saldoDisponible, boolean estado) {
    }

    public static ReportResponse from(AccountStatement statement) {
        return new ReportResponse(statement.clientId(), statement.customerName(), statement.from(),
                statement.to(),
                statement.accounts().stream()
                        .map(a -> new AccountSummaryResponse(a.accountNumber(), a.type().label(),
                                a.initialBalance(), a.availableBalance(), a.active()))
                        .toList(),
                statement.lines().stream().map(StatementRowResponse::from).toList());
    }
}
