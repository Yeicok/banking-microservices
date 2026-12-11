package com.bank.account.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bank.account.domain.exception.BusinessRuleException;
import com.bank.account.domain.exception.DomainValidationException;
import com.bank.account.domain.exception.InsufficientBalanceException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class AccountTest {

    private final LocalDateTime at = LocalDateTime.of(2022, 2, 10, 9, 0);

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void deposit_increasesBalance() {
        Account account = Account.open("225487", AccountType.CHECKING, bd("100"), "jlema");

        Movement m = account.applyMovement(bd("600"), at);

        assertThat(account.getAvailableBalance()).isEqualTo(bd("700.00"));
        assertThat(m.getType()).isEqualTo(MovementType.DEPOSIT);
        assertThat(m.getBalance()).isEqualTo(bd("700.00"));
    }

    @Test
    void withdrawalToExactlyZero_isAllowed() {
        Account account = Account.open("496825", AccountType.SAVINGS, bd("540"), "mmontalvo");

        Movement m = account.applyMovement(bd("-540"), at);

        assertThat(account.getAvailableBalance()).isEqualTo(bd("0.00"));
        assertThat(m.getType()).isEqualTo(MovementType.WITHDRAWAL);
    }

    @Test
    void withdrawalBeyondBalance_throwsSaldoNoDisponible() {
        Account account = Account.open("495878", AccountType.SAVINGS, bd("0"), "jlema");

        assertThatThrownBy(() -> account.applyMovement(bd("-1"), at))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Saldo no disponible");
        assertThat(account.getAvailableBalance()).isEqualTo(bd("0.00"));
    }

    @Test
    void zeroValue_isRejected() {
        Account account = Account.open("225487", AccountType.CHECKING, bd("100"), "jlema");

        assertThatThrownBy(() -> account.applyMovement(BigDecimal.ZERO, at))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void inactiveAccount_rejectsMovement() {
        Account account = Account.open("225487", AccountType.CHECKING, bd("100"), "jlema");
        account.deactivate();

        assertThatThrownBy(() -> account.applyMovement(bd("10"), at))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void reviseMovement_recomputesFromBalanceBefore() {
        Account account = Account.open("225487", AccountType.CHECKING, bd("2000"), "jlema");
        Movement m = account.applyMovement(bd("-575"), at);
        assertThat(m.getBalance()).isEqualTo(bd("1425.00"));

        account.reviseMovement(m, bd("-1000"));

        assertThat(account.getAvailableBalance()).isEqualTo(bd("1000.00"));
        assertThat(m.getValue()).isEqualTo(bd("-1000.00"));
        assertThat(m.getBalance()).isEqualTo(bd("1000.00"));
    }

    @Test
    void reviseMovement_intoNegative_throwsSaldoNoDisponible() {
        Account account = Account.open("225487", AccountType.CHECKING, bd("2000"), "jlema");
        Movement m = account.applyMovement(bd("-575"), at);

        assertThatThrownBy(() -> account.reviseMovement(m, bd("-2500")))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(account.getAvailableBalance()).isEqualTo(bd("1425.00"));
        assertThat(m.getValue()).isEqualTo(bd("-575.00"));
    }

    @Test
    void fromLabel_unknown_throws() {
        assertThatThrownBy(() -> AccountType.fromLabel("Plazo"))
                .isInstanceOf(DomainValidationException.class);
    }
}
