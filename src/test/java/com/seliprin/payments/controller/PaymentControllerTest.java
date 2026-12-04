package com.seliprin.payments.controller;

import com.seliprin.payments.domain.Payment;
import com.seliprin.payments.exception.PaymentNotFoundException;
import com.seliprin.payments.integration.pagsmile.PagsmileException;
import com.seliprin.payments.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    private static final String VALID_BODY = """
            {
              "description": "E-book: Java para iniciantes",
              "amount": 39.90,
              "customerName": "Maria Silva",
              "customerEmail": "maria@example.com",
              "customerDocument": "11032341882"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PaymentService service;

    @Test
    void createReturns201WithLocationAndMaskedCpf() throws Exception {
        Payment payment = Payment.create("E-book", new BigDecimal("39.90"), "Maria", "maria@example.com", "11032341882");
        when(service.create(any())).thenReturn(payment);

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/payments/" + payment.getId())))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.customerDocument").value("***.323.418-**"));
    }

    @Test
    void createReturns400WithFieldErrorsForInvalidBody() throws Exception {
        String invalid = """
                {"description": "", "amount": -1, "customerName": "Maria",
                 "customerEmail": "not-an-email", "customerDocument": "12345678900"}
                """;

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.customerEmail").exists())
                .andExpect(jsonPath("$.errors.customerDocument").exists());

        verifyNoInteractions(service);
    }

    @Test
    void createReturns400ForMalformedJson() throws Exception {
        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createReturns422WhenGatewayRefuses() throws Exception {
        when(service.create(any())).thenThrow(new PagsmileException("Pagamento recusado pelo gateway", false, null));

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Pagamento recusado"));
    }

    @Test
    void createReturns502WhenGatewayIsUnavailable() throws Exception {
        when(service.create(any())).thenThrow(new PagsmileException("timeout", true, null));

        mvc.perform(post("/api/v1/payments").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Gateway indisponível"));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.findById(id)).thenThrow(new PaymentNotFoundException(id));

        mvc.perform(get("/api/v1/payments/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Pagamento não encontrado"));
    }

    @Test
    void findByIdReturns400ForInvalidUuid() throws Exception {
        mvc.perform(get("/api/v1/payments/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void syncReturns409OnInvalidTransition() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.syncStatus(id)).thenThrow(new IllegalStateException("já está PAID"));

        mvc.perform(post("/api/v1/payments/{id}/sync", id))
                .andExpect(status().isConflict());
    }

    @Test
    void listRejectsPageSizeAboveLimit() throws Exception {
        mvc.perform(get("/api/v1/payments").param("size", "500"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownRouteReturns404InsteadOf500() throws Exception {
        mvc.perform(get("/favicon.ico"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodReturns405() throws Exception {
        mvc.perform(delete("/api/v1/payments"))
                .andExpect(status().isMethodNotAllowed());
    }
}
