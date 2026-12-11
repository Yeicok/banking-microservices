package com.bank.customer.infrastructure.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.customer.application.CustomerService;
import com.bank.customer.application.command.CreateCustomerCommand;
import com.bank.customer.domain.exception.CustomerNotFoundException;
import com.bank.customer.domain.model.Customer;
import com.bank.customer.domain.model.Gender;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    private static final String VALID_BODY = """
            {"nombre":"Jose Lema","genero":"MASCULINO","edad":30,"identificacion":"1712345678",
             "direccion":"Otavalo sn y principal","telefono":"098254785","clienteId":"jlema",
             "contrasena":"1234","estado":true}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void post_returns201WithLocationAndNoPassword() throws Exception {
        Customer saved = Customer.restore(1L, "Jose Lema", Gender.MALE, 30, "1712345678",
                "Otavalo sn y principal", "098254785", "jlema", "hash", true);
        given(customerService.create(any(CreateCustomerCommand.class))).willReturn(saved);

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/clientes/1")))
                .andExpect(jsonPath("$.clienteId").value("jlema"))
                .andExpect(jsonPath("$.contrasena").doesNotExist())
                .andExpect(jsonPath("$.genero").value("MASCULINO"));
    }

    @Test
    void post_invalidBody_returns400WithErrors() throws Exception {
        String body = VALID_BODY.replace("\"nombre\":\"Jose Lema\"", "\"nombre\":\"\"");

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").exists());
    }

    @Test
    void get_unknown_returns404ProblemDetail() throws Exception {
        given(customerService.getById(eq(99L))).willThrow(new CustomerNotFoundException(99L));

        mockMvc.perform(get("/api/clientes/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Cliente no encontrado"));
    }

    @Test
    void delete_returns204() throws Exception {
        doNothing().when(customerService).delete(1L);

        mockMvc.perform(delete("/api/clientes/1")).andExpect(status().isNoContent());
    }

    @Test
    void get_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/clientes/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void delete_onCollection_returns405() throws Exception {
        mockMvc.perform(delete("/api/clientes")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void post_passwordLongerThan72_returns400() throws Exception {
        String body = VALID_BODY.replace("\"contrasena\":\"1234\"", "\"contrasena\":\"" + "a".repeat(73) + "\"");

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.contrasena").exists());
    }

    @Test
    void post_nameLongerThan100_returns400() throws Exception {
        String body = VALID_BODY.replace("\"nombre\":\"Jose Lema\"", "\"nombre\":\"" + "a".repeat(101) + "\"");

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.nombre").exists());
    }

    @Test
    void post_dataIntegrityViolation_returns409WithoutSqlDetails() throws Exception {
        given(customerService.create(any(CreateCustomerCommand.class)))
                .willThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"));

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail")
                        .value("Conflicto de datos: el recurso ya existe o viola una restricción"));
    }

    @Test
    void post_optimisticLockFailure_returns409() throws Exception {
        given(customerService.create(any(CreateCustomerCommand.class)))
                .willThrow(new ObjectOptimisticLockingFailureException(Customer.class, 1L));

        mockMvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Conflicto de concurrencia, reintente la operación"));
    }
}
