package com.bank.customer.infrastructure.web;

import com.bank.customer.application.CustomerService;
import com.bank.customer.domain.model.Customer;
import com.bank.customer.infrastructure.web.dto.CustomerPatchRequest;
import com.bank.customer.infrastructure.web.dto.CustomerRequest;
import com.bank.customer.infrastructure.web.dto.CustomerResponse;
import com.bank.customer.infrastructure.web.dto.CustomerUpdateRequest;
import com.bank.customer.infrastructure.web.dto.CustomerWebMapper;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        Customer created = customerService.create(CustomerWebMapper.toCommand(request));
        return ResponseEntity.created(URI.create("/api/clientes/" + created.getId()))
                .body(CustomerWebMapper.toResponse(created));
    }

    @GetMapping
    public List<CustomerResponse> getAll() {
        return customerService.getAll().stream().map(CustomerWebMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable Long id) {
        return CustomerWebMapper.toResponse(customerService.getById(id));
    }

    @PutMapping("/{id}")
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerUpdateRequest request) {
        return CustomerWebMapper.toResponse(customerService.update(id, CustomerWebMapper.toCommand(request)));
    }

    @PatchMapping("/{id}")
    public CustomerResponse patch(@PathVariable Long id, @Valid @RequestBody CustomerPatchRequest request) {
        return CustomerWebMapper.toResponse(customerService.patch(id, CustomerWebMapper.toCommand(request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
