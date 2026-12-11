package com.bank.account.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.account.application.AccountService;
import com.bank.account.application.command.CreateAccountCommand;
import com.bank.account.domain.exception.CustomerNotFoundException;
import com.bank.account.domain.model.Account;
import com.bank.account.domain.model.AccountType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    private static final String BODY = """
            {"numeroCuenta":"585545","tipoCuenta":"%s","saldoInicial":1000,"estado":true,"clienteId":"jlema"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @Test
    void post_returns201WithLocation() throws Exception {
        Account saved = Account.restore(1L, "585545", AccountType.CHECKING, new BigDecimal("1000"),
                new BigDecimal("1000"), true, "jlema");
        given(accountService.create(any(CreateAccountCommand.class))).willReturn(saved);

        mockMvc.perform(post("/api/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("Corriente")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/cuentas/585545")))
                .andExpect(jsonPath("$.tipoCuenta").value("Corriente"))
                .andExpect(jsonPath("$.saldoDisponible").value(1000.0));
    }

    @Test
    void post_unknownCustomer_returns404() throws Exception {
        given(accountService.create(any(CreateAccountCommand.class)))
                .willThrow(new CustomerNotFoundException("jlema"));

        mockMvc.perform(post("/api/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("Corriente")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cliente no encontrado"));
    }

    @Test
    void post_invalidTipo_returns400() throws Exception {
        mockMvc.perform(post("/api/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("Premium")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.tipoCuenta").exists());
    }
}
