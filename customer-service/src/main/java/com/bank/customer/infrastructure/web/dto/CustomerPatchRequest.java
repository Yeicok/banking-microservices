package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** All fields optional; null means "keep the current value". */
public record CustomerPatchRequest(
        String nombre,
        @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "must be MASCULINO, FEMENINO or OTRO") String genero,
        Integer edad,
        String direccion,
        String telefono,
        @Size(min = 4) String contrasena,
        Boolean estado) {
}
