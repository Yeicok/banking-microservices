package com.bank.customer.domain.model;

import com.bank.customer.domain.exception.DomainValidationException;
import java.util.regex.Pattern;

public abstract class Person {

    private static final Pattern PHONE = Pattern.compile("^\\d{7,15}$");
    private static final int MIN_AGE = 18;
    private static final int MAX_AGE = 120;

    private final Long id;
    private final String identification;
    private String name;
    private Gender gender;
    private int age;
    private String address;
    private String phone;

    protected Person(Long id, String name, Gender gender, int age, String identification,
                     String address, String phone) {
        requireNotBlank(identification, "La identificación");
        validatePersonalData(name, gender, age, address, phone);
        this.id = id;
        this.identification = identification;
        this.name = name;
        this.gender = gender;
        this.age = age;
        this.address = address;
        this.phone = phone;
    }

    protected void updatePersonalData(String name, Gender gender, int age, String address, String phone) {
        validatePersonalData(name, gender, age, address, phone);
        this.name = name;
        this.gender = gender;
        this.age = age;
        this.address = address;
        this.phone = phone;
    }

    private static void validatePersonalData(String name, Gender gender, int age, String address, String phone) {
        requireNotBlank(name, "El nombre");
        requireNotBlank(address, "La dirección");
        if (gender == null) {
            throw new DomainValidationException("El género es obligatorio");
        }
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new DomainValidationException("La edad debe estar entre " + MIN_AGE + " y " + MAX_AGE);
        }
        if (phone == null || !PHONE.matcher(phone).matches()) {
            throw new DomainValidationException("El teléfono debe tener entre 7 y 15 dígitos");
        }
    }

    protected static void requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(field + " no puede estar vacío");
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Gender getGender() {
        return gender;
    }

    public int getAge() {
        return age;
    }

    public String getIdentification() {
        return identification;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }
}
