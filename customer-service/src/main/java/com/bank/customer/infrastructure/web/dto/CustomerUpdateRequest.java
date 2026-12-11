package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Full replacement of mutable fields; {@code contrasena} is optional (null keeps the current one). */
public record CustomerUpdateRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "debe ser MASCULINO, FEMENINO u OTRO") String genero,
        @NotNull Integer edad,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Size(max = 15) String telefono,
        @Size(min = 4, max = 72) String contrasena,
        @NotNull Boolean estado) {
}
