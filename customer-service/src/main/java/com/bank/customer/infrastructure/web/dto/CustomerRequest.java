package com.bank.customer.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Pattern(regexp = "MASCULINO|FEMENINO|OTRO", message = "debe ser MASCULINO, FEMENINO u OTRO") String genero,
        @NotNull Integer edad,
        @NotBlank @Size(max = 20) String identificacion,
        @NotBlank @Size(max = 200) String direccion,
        @NotBlank @Size(max = 15) String telefono,
        @NotBlank @Size(max = 30) String clienteId,
        @NotBlank @Size(min = 4, max = 72) String contrasena,
        Boolean estado) {
}
