package com.bank.customer.application.command;

import com.bank.customer.domain.model.Gender;

public record UpdateCustomerCommand(String name, Gender gender, int age, String address, String phone,
                                    String password, boolean active) {
}
