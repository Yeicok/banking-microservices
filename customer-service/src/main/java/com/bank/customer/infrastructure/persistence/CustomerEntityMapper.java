package com.bank.customer.infrastructure.persistence;

import com.bank.customer.domain.model.Customer;

final class CustomerEntityMapper {

    private CustomerEntityMapper() {
    }

    static Customer toDomain(CustomerEntity e) {
        return Customer.restore(e.getId(), e.getName(), e.getGender(), e.getAge(), e.getIdentification(),
                e.getAddress(), e.getPhone(), e.getClientId(), e.getPasswordHash(), e.isActive());
    }

    static CustomerEntity toEntity(Customer c) {
        CustomerEntity e = new CustomerEntity();
        e.setId(c.getId());
        e.setName(c.getName());
        e.setGender(c.getGender());
        e.setAge(c.getAge());
        e.setIdentification(c.getIdentification());
        e.setAddress(c.getAddress());
        e.setPhone(c.getPhone());
        e.setClientId(c.getClientId());
        e.setPasswordHash(c.getPasswordHash());
        e.setActive(c.isActive());
        return e;
    }
}
