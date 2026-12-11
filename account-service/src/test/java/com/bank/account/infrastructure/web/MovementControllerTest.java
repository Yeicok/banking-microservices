package com.bank.account.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.account.application.MovementService;
import com.bank.account.domain.exception.InsufficientBalanceException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MovementController.class)
class MovementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovementService movementService;

    @Test
    void post_overdraft_returns422SaldoNoDisponible() throws Exception {
        given(movementService.register(any(String.class), any(BigDecimal.class)))
                .willThrow(new InsufficientBalanceException());

        mockMvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"478758\",\"valor\":-575}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"));
    }

    @Test
    void post_missingValor_returns400() throws Exception {
        mockMvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"478758\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.valor").exists());
    }

    @Test
    void post_valorTooManyDigits_returns400() throws Exception {
        mockMvc.perform(post("/api/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numeroCuenta\":\"478758\",\"valor\":12345678901234}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.valor").exists());
    }
}
