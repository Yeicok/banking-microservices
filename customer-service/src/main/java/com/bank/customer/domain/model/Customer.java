package com.bank.customer.domain.model;

import com.bank.customer.domain.exception.DomainValidationException;
import java.util.regex.Pattern;

public class Customer extends Person {

    private static final Pattern CLIENT_ID = Pattern.compile("^[a-zA-Z0-9._-]{3,30}$");

    private final String clientId;
    private String passwordHash;
    private boolean active;

    private Customer(Long id, String name, Gender gender, int age, String identification,
                     String address, String phone, String clientId, String passwordHash, boolean active) {
        super(id, name, gender, age, identification, address, phone);
        if (clientId == null || !CLIENT_ID.matcher(clientId).matches()) {
            throw new DomainValidationException("El clienteId debe tener entre 3 y 30 caracteres: letras, dígitos, '.', '_' o '-'");
        }
        requireNotBlank(passwordHash, "La contraseña");
        this.clientId = clientId;
        this.passwordHash = passwordHash;
        this.active = active;
    }

    public static Customer create(String name, Gender gender, int age, String identification,
                                  String address, String phone, String clientId, String passwordHash) {
        return new Customer(null, name, gender, age, identification, address, phone,
                clientId, passwordHash, true);
    }

    public static Customer restore(Long id, String name, Gender gender, int age, String identification,
                                   String address, String phone, String clientId, String passwordHash,
                                   boolean active) {
        return new Customer(id, name, gender, age, identification, address, phone,
                clientId, passwordHash, active);
    }

    public void update(String name, Gender gender, int age, String address, String phone, boolean active) {
        updatePersonalData(name, gender, age, address, phone);
        this.active = active;
    }

    public void changePassword(String passwordHash) {
        requireNotBlank(passwordHash, "La contraseña");
        this.passwordHash = passwordHash;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }

    public String getClientId() {
        return clientId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
