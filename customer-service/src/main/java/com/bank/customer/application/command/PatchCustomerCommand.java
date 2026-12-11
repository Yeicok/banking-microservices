package com.bank.customer.application.command;

import com.bank.customer.domain.model.Gender;

/** Null fields mean "keep the current value". */
public record PatchCustomerCommand(String name, Gender gender, Integer age, String address, String phone,
                                   String password, Boolean active) {
}
