package com.bank.account.application.report;

import com.bank.account.domain.model.AccountType;
import java.math.BigDecimal;

public record AccountSummary(String accountNumber, AccountType type, BigDecimal initialBalance,
                             BigDecimal availableBalance, boolean active) {
}
