package com.bank.account.infrastructure.persistence;

import com.bank.account.domain.model.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

@Entity
@Table(name = "account")
public class AccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 10)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType accountType;

    @Column(name = "initial_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal initialBalance;

    @Column(name = "available_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal availableBalance;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "client_id", nullable = false, length = 30)
    private String clientId;

    @Version
    private Long version;

    protected AccountEntity() {
    }

    public AccountEntity(Long id, String number, AccountType accountType, BigDecimal initialBalance,
                         BigDecimal availableBalance, boolean active, String clientId) {
        this.id = id;
        this.number = number;
        this.accountType = accountType;
        this.initialBalance = initialBalance;
        this.availableBalance = availableBalance;
        this.active = active;
        this.clientId = clientId;
    }

    public Long getId() { return id; }
    public String getNumber() { return number; }
    public AccountType getAccountType() { return accountType; }
    public BigDecimal getInitialBalance() { return initialBalance; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public boolean isActive() { return active; }
    public String getClientId() { return clientId; }
    public Long getVersion() { return version; }

    public void setAccountType(AccountType accountType) { this.accountType = accountType; }
    public void setAvailableBalance(BigDecimal availableBalance) { this.availableBalance = availableBalance; }
    public void setActive(boolean active) { this.active = active; }
}
