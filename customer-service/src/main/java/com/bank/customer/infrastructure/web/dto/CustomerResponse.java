package com.bank.customer.infrastructure.web.dto;

public record CustomerResponse(Long id, String nombre, String genero, Integer edad, String identificacion,
                               String direccion, String telefono, String clienteId, Boolean estado) {
}
