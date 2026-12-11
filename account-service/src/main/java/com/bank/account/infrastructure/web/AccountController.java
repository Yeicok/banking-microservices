package com.bank.account.infrastructure.web;

import com.bank.account.application.AccountService;
import com.bank.account.domain.model.Account;
import com.bank.account.infrastructure.web.dto.AccountPatchRequest;
import com.bank.account.infrastructure.web.dto.AccountRequest;
import com.bank.account.infrastructure.web.dto.AccountResponse;
import com.bank.account.infrastructure.web.dto.AccountUpdateRequest;
import com.bank.account.infrastructure.web.dto.AccountWebMapper;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cuentas")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody AccountRequest request) {
        Account created = accountService.create(AccountWebMapper.toCommand(request));
        return ResponseEntity.created(URI.create("/api/cuentas/" + created.getNumber()))
                .body(AccountWebMapper.toResponse(created));
    }

    @GetMapping
    public List<AccountResponse> getAll(@RequestParam(required = false) String clienteId) {
        return accountService.getAll(clienteId).stream().map(AccountWebMapper::toResponse).toList();
    }

    @GetMapping("/{numeroCuenta}")
    public AccountResponse getByNumber(@PathVariable String numeroCuenta) {
        return AccountWebMapper.toResponse(accountService.getByNumber(numeroCuenta));
    }

    @PutMapping("/{numeroCuenta}")
    public AccountResponse update(@PathVariable String numeroCuenta,
                                  @Valid @RequestBody AccountUpdateRequest request) {
        return AccountWebMapper.toResponse(accountService.update(numeroCuenta, AccountWebMapper.toCommand(request)));
    }

    @PatchMapping("/{numeroCuenta}")
    public AccountResponse patch(@PathVariable String numeroCuenta,
                                 @Valid @RequestBody AccountPatchRequest request) {
        return AccountWebMapper.toResponse(accountService.update(numeroCuenta, AccountWebMapper.toCommand(request)));
    }
}
