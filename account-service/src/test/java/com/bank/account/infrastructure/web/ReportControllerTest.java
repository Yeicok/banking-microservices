package com.bank.account.infrastructure.web;

import static org.hamcrest.Matchers.closeTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.account.application.ReportService;
import com.bank.account.application.report.AccountStatement;
import com.bank.account.application.report.AccountSummary;
import com.bank.account.application.report.StatementLine;
import com.bank.account.domain.model.AccountType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReportController.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReportService reportService;

    @Test
    void get_returnsExampleJsonKeys() throws Exception {
        AccountStatement statement = new AccountStatement("mmontalvo", "Marianela Montalvo",
                LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10),
                List.of(new AccountSummary("225487", AccountType.CHECKING, new BigDecimal("100.00"),
                        new BigDecimal("700.00"), true)),
                List.of(new StatementLine(LocalDateTime.of(2022, 2, 10, 10, 0), "Marianela Montalvo", "225487",
                        AccountType.CHECKING, new BigDecimal("100.00"), true, new BigDecimal("600.00"),
                        new BigDecimal("700.00"))));
        given(reportService.generate("mmontalvo", LocalDate.of(2022, 2, 1), LocalDate.of(2022, 2, 10)))
                .willReturn(statement);

        mockMvc.perform(get("/api/reportes").param("fecha", "2022-02-01,2022-02-10").param("cliente", "mmontalvo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movimientos[0].Fecha").value("10/2/2022"))
                .andExpect(jsonPath("$.movimientos[0]['Numero Cuenta']").value("225487"))
                .andExpect(jsonPath("$.movimientos[0].Tipo").value("Corriente"))
                .andExpect(jsonPath("$.movimientos[0].Estado").value(true))
                .andExpect(jsonPath("$.movimientos[0]['Saldo Disponible']", closeTo(700.00, 0.001)))
                .andExpect(jsonPath("$.cuentas[0].numeroCuenta").value("225487"));
    }

    @Test
    void get_malformedFecha_returns400() throws Exception {
        mockMvc.perform(get("/api/reportes").param("fecha", "10/02/2022").param("cliente", "mmontalvo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_missingCliente_returns400() throws Exception {
        mockMvc.perform(get("/api/reportes").param("fecha", "2022-02-01,2022-02-10"))
                .andExpect(status().isBadRequest());
    }
}
