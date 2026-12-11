package com.bank.account.application.command;

import com.bank.account.domain.model.AccountType;

/** Null fields mean "keep the current value". */
public record UpdateAccountCommand(AccountType type, Boolean active) {
}
