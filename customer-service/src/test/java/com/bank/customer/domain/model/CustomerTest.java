package com.bank.customer.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bank.customer.domain.exception.DomainValidationException;
import org.junit.jupiter.api.Test;

class CustomerTest {

    private static Customer customer(int age, String phone, String clientId) {
        return Customer.create("Jose Lema", Gender.MALE, age, "1001001001",
                "Otavalo sn y principal", phone, clientId, "hash");
    }

    private static Customer validCustomer() {
        return customer(35, "098254785", "jlema");
    }

    @Test
    void create_setsActiveAndKeepsData() {
        Customer c = validCustomer();

        assertThat(c.isActive()).isTrue();
        assertThat(c.getName()).isEqualTo("Jose Lema");
        assertThat(c.getClientId()).isEqualTo("jlema");
        assertThat(c).isInstanceOf(Person.class);
    }

    @Test
    void create_rejectsUnderage() {
        assertThatThrownBy(() -> customer(17, "098254785", "jlema"))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void create_rejectsInvalidPhone() {
        assertThatThrownBy(() -> customer(35, "09-82", "jlema"))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void create_rejectsBlankClientId() {
        assertThatThrownBy(() -> customer(35, "098254785", " "))
                .isInstanceOf(DomainValidationException.class);
    }

    @Test
    void deactivate_setsInactive() {
        Customer c = validCustomer();

        c.deactivate();

        assertThat(c.isActive()).isFalse();
    }

    @Test
    void update_keepsClientIdAndIdentification() {
        Customer c = validCustomer();

        c.update("Jose L.", Gender.MALE, 36, "Nueva 123", "098254786", false);

        assertThat(c.getClientId()).isEqualTo("jlema");
        assertThat(c.getIdentification()).isEqualTo("1001001001");
        assertThat(c.getAddress()).isEqualTo("Nueva 123");
        assertThat(c.isActive()).isFalse();
    }
}
