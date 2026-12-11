package com.bank.account.infrastructure.web.dto;

import com.bank.account.application.report.StatementLine;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@JsonPropertyOrder({"Fecha", "Cliente", "Numero Cuenta", "Tipo", "Saldo Inicial", "Estado", "Movimiento",
        "Saldo Disponible"})
public record StatementRowResponse(
        @JsonProperty("Fecha") String fecha,
        @JsonProperty("Cliente") String cliente,
        @JsonProperty("Numero Cuenta") String numeroCuenta,
        @JsonProperty("Tipo") String tipo,
        @JsonProperty("Saldo Inicial") BigDecimal saldoInicial,
        @JsonProperty("Estado") boolean estado,
        @JsonProperty("Movimiento") BigDecimal movimiento,
        @JsonProperty("Saldo Disponible") BigDecimal saldoDisponible) {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d/M/yyyy");

    public static StatementRowResponse from(StatementLine line) {
        return new StatementRowResponse(line.date().format(DATE_FORMAT), line.customerName(),
                line.accountNumber(), line.type().label(), line.balanceBefore(), line.active(),
                line.value(), line.balanceAfter());
    }
}
