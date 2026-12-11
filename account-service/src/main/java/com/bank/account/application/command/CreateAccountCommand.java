package com.bank.account.application.command;

import com.bank.account.domain.model.AccountType;
import java.math.BigDecimal;

public record CreateAccountCommand(String number, AccountType type, BigDecimal initialBalance,
                                   Boolean active, String clientId) {
}
