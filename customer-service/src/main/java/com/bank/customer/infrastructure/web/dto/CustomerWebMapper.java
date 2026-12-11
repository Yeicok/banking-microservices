package com.bank.customer.infrastructure.web.dto;

import com.bank.customer.application.command.CreateCustomerCommand;
import com.bank.customer.application.command.PatchCustomerCommand;
import com.bank.customer.application.command.UpdateCustomerCommand;
import com.bank.customer.domain.model.Customer;
import com.bank.customer.domain.model.Gender;

public final class CustomerWebMapper {

    private CustomerWebMapper() {
    }

    public static CreateCustomerCommand toCommand(CustomerRequest request) {
        return new CreateCustomerCommand(request.nombre(), toGender(request.genero()), request.edad(),
                request.identificacion(), request.direccion(), request.telefono(), request.clienteId(),
                request.contrasena(), request.estado());
    }

    public static UpdateCustomerCommand toCommand(CustomerUpdateRequest request) {
        return new UpdateCustomerCommand(request.nombre(), toGender(request.genero()), request.edad(),
                request.direccion(), request.telefono(), request.contrasena(), request.estado());
    }

    public static PatchCustomerCommand toCommand(CustomerPatchRequest request) {
        return new PatchCustomerCommand(request.nombre(), toGender(request.genero()), request.edad(),
                request.direccion(), request.telefono(), request.contrasena(), request.estado());
    }

    public static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getName(), toApiGender(customer.getGender()),
                customer.getAge(), customer.getIdentification(), customer.getAddress(), customer.getPhone(),
                customer.getClientId(), customer.isActive());
    }

    static Gender toGender(String value) {
        if (value == null) {
            return null;
        }
        return switch (value) {
            case "MASCULINO" -> Gender.MALE;
            case "FEMENINO" -> Gender.FEMALE;
            case "OTRO" -> Gender.OTHER;
            default -> throw new IllegalArgumentException("Unknown genero: " + value);
        };
    }

    static String toApiGender(Gender gender) {
        return switch (gender) {
            case MALE -> "MASCULINO";
            case FEMALE -> "FEMENINO";
            case OTHER -> "OTRO";
        };
    }
}
