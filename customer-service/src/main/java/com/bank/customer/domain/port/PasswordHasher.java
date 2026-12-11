package com.bank.customer.domain.port;

public interface PasswordHasher {

    String hash(String raw);
}
