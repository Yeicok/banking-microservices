package com.bank.account.application.report;

import com.bank.account.domain.model.AccountType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StatementLine(LocalDateTime date, String customerName, String accountNumber, AccountType type,
                            BigDecimal balanceBefore, boolean active, BigDecimal value,
                            BigDecimal balanceAfter) {
}
