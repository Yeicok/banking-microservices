package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Full replacement of mutable fields; {@code contrasena} is optional (null keeps the current one). */
public record CustomerUpdateRequest(
        @NotBlank String nombre,
        @NotBlank @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "must be MASCULINO, FEMENINO or OTRO") String genero,
        @NotNull Integer edad,
        @NotBlank String direccion,
        @NotBlank String telefono,
        @Size(min = 4) String contrasena,
        @NotNull Boolean estado) {
}
