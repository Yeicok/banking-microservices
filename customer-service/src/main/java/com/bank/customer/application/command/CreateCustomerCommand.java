package com.bank.customer.application.command;

import com.bank.customer.domain.model.Gender;

public record CreateCustomerCommand(String name, Gender gender, int age, String identification,
                                    String address, String phone, String clientId, String password,
                                    Boolean active) {
}
