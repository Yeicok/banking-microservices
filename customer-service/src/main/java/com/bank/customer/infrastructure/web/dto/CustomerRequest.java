package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank String nombre,
        @NotBlank @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "must be MASCULINO, FEMENINO or OTRO") String genero,
        @NotNull Integer edad,
        @NotBlank String identificacion,
        @NotBlank String direccion,
        @NotBlank String telefono,
        @NotBlank String clienteId,
        @NotBlank @Size(min = 4) String contrasena,
        Boolean estado) {
}
