package com.bank.account.application.report;

import java.time.LocalDate;
import java.util.List;

public record AccountStatement(String clientId, String customerName, LocalDate from, LocalDate to,
                               List<AccountSummary> accounts, List<StatementLine> lines) {
}
