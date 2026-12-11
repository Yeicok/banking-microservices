package com.bank.account.infrastructure.web;

import com.bank.account.application.MovementService;
import com.bank.account.domain.model.Movement;
import com.bank.account.infrastructure.web.dto.MovementRequest;
import com.bank.account.infrastructure.web.dto.MovementResponse;
import com.bank.account.infrastructure.web.dto.MovementUpdateRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movimientos")
public class MovementController {

    private final MovementService movementService;

    public MovementController(MovementService movementService) {
        this.movementService = movementService;
    }

    @PostMapping
    public ResponseEntity<MovementResponse> register(@Valid @RequestBody MovementRequest request) {
        Movement created = movementService.register(request.numeroCuenta(), request.valor());
        return ResponseEntity.created(URI.create("/api/movimientos/" + created.getId()))
                .body(MovementResponse.from(created));
    }

    @GetMapping
    public List<MovementResponse> getAll(@RequestParam(required = false) String numeroCuenta) {
        return movementService.getAll(numeroCuenta).stream().map(MovementResponse::from).toList();
    }

    @GetMapping("/{id}")
    public MovementResponse getById(@PathVariable Long id) {
        return MovementResponse.from(movementService.getById(id));
    }

    @PutMapping("/{id}")
    public MovementResponse update(@PathVariable Long id, @Valid @RequestBody MovementUpdateRequest request) {
        return MovementResponse.from(movementService.update(id, request.valor()));
    }
}
