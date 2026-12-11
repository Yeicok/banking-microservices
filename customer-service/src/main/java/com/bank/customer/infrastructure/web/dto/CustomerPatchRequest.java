package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** All fields optional; null means "keep the current value". */
public record CustomerPatchRequest(
        @Size(max = 100) String nombre,
        @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "debe ser MASCULINO, FEMENINO u OTRO") String genero,
        Integer edad,
        @Size(max = 200) String direccion,
        @Size(max = 15) String telefono,
        @Size(min = 4, max = 72) String contrasena,
        Boolean estado) {
}
