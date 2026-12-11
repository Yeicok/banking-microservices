package com.bank.account.infrastructure.web.dto;

import com.bank.account.application.command.CreateAccountCommand;
import com.bank.account.application.command.UpdateAccountCommand;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.AccountType;

public final class AccountWebMapper {

    private AccountWebMapper() {
    }

    public static CreateAccountCommand toCommand(AccountRequest r) {
        return new CreateAccountCommand(r.numeroCuenta(), AccountType.fromLabel(r.tipoCuenta()),
                r.saldoInicial(), r.estado(), r.clienteId());
    }

    public static UpdateAccountCommand toCommand(AccountUpdateRequest r) {
        return new UpdateAccountCommand(AccountType.fromLabel(r.tipoCuenta()), r.estado());
    }

    public static UpdateAccountCommand toCommand(AccountPatchRequest r) {
        AccountType type = r.tipoCuenta() == null ? null : AccountType.fromLabel(r.tipoCuenta());
        return new UpdateAccountCommand(type, r.estado());
    }

    public static AccountResponse toResponse(Account a) {
        return new AccountResponse(a.getNumber(), a.getType().label(), a.getInitialBalance(),
                a.getAvailableBalance(), a.isActive(), a.getClientId());
    }
}
