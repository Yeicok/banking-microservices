package com.bank.account.infrastructure.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class DateRangeParser {

    private static final String MESSAGE = "Formato de fecha inválido. Use fecha=yyyy-MM-dd,yyyy-MM-dd";

    private DateRangeParser() {
    }

    public record DateRange(LocalDate from, LocalDate to) {
    }

    public static DateRange parse(String fecha) {
        if (fecha == null || fecha.isBlank()) {
            throw new IllegalArgumentException(MESSAGE);
        }
        String[] parts = fecha.split(",", -1);
        if (parts.length > 2) {
            throw new IllegalArgumentException(MESSAGE);
        }
        try {
            LocalDate from = LocalDate.parse(parts[0].trim());
            LocalDate to = parts.length == 2 ? LocalDate.parse(parts[1].trim()) : from;
            return new DateRange(from, to);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(MESSAGE, e);
        }
    }
}
