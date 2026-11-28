package com.primehaven.payment.contract;

import com.primehaven.payment.controller.PaymentController;
import com.primehaven.payment.dto.PaymentRequest;
import com.primehaven.payment.dto.PaymentResponse;
import com.primehaven.payment.exception.GlobalExceptionHandler;
import com.primehaven.payment.exception.ResourceNotFoundException;
import com.primehaven.payment.service.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@Import(GlobalExceptionHandler.class)
@DisplayName("Payment API Contract Tests (Gateway OpenAPI Schema Alignment)")
class PaymentApiContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    @DisplayName("POST /payments/process adheres to 201 Created response schema")
    void processPaymentMatchesOpenApiContract() throws Exception {
        PaymentResponse stubbed = new PaymentResponse(
                1L,
                "TXN-20261129-A1B2C3D4",
                1L,
                1L,
                "2400032271cse1@gmail.com",
                "Sudheeshna",
                new BigDecimal("50000.00"),
                "UPI",
                "SUCCESS",
                LocalDateTime.of(2026, 11, 29, 2, 0, 0),
                "Payment processed successfully. Email confirmation sent to 2400032271cse1@gmail.com",
                true
        );
        when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(stubbed);

        String requestPayload = """
                {
                  "propertyId": 1,
                  "payerUserId": 1,
                  "payerEmail": "2400032271cse1@gmail.com",
                  "payerName": "Sudheeshna",
                  "amount": 50000.00,
                  "paymentMethod": "UPI"
                }
                """;

        mockMvc.perform(post("/payments/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestPayload))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.transactionId").value("TXN-20261129-A1B2C3D4"))
                .andExpect(jsonPath("$.propertyId").value(1))
                .andExpect(jsonPath("$.payerUserId").value(1))
                .andExpect(jsonPath("$.payerEmail").value("2400032271cse1@gmail.com"))
                .andExpect(jsonPath("$.payerName").value("Sudheeshna"))
                .andExpect(jsonPath("$.amount").value(50000.00))
                .andExpect(jsonPath("$.paymentMethod").value("UPI"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.paymentDate").exists())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.emailNotificationSent").value(true));
    }

    @Test
    @DisplayName("POST /payments/process returns 400 Bad Request with structured validationErrors contract")
    void invalidPayloadReturnsValidationErrorContract() throws Exception {
        String invalidPayload = """
                {
                  "propertyId": -1,
                  "payerUserId": null,
                  "payerEmail": "invalid-email",
                  "payerName": "",
                  "amount": 0,
                  "paymentMethod": "INVALID"
                }
                """;

        mockMvc.perform(post("/payments/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.validationErrors.propertyId").exists())
                .andExpect(jsonPath("$.validationErrors.payerUserId").exists())
                .andExpect(jsonPath("$.validationErrors.payerEmail").exists())
                .andExpect(jsonPath("$.validationErrors.payerName").exists())
                .andExpect(jsonPath("$.validationErrors.amount").exists())
                .andExpect(jsonPath("$.validationErrors.paymentMethod").exists());
    }

    @Test
    @DisplayName("GET endpoints (/payments, /payments/{id}, /payments/user/{userId}) adhere to contract and 404 schema")
    void getEndpointsMatchContract() throws Exception {
        PaymentResponse item = new PaymentResponse(
                1L, "TXN-20261129-11112222", 1L, 1L,
                "buyer@primehaven.com", "Sudheeshna",
                new BigDecimal("15000.00"), "UPI", "SUCCESS",
                LocalDateTime.now(), "Payment record retrieved", true);

        when(paymentService.getAllPayments()).thenReturn(List.of(item));
        when(paymentService.getPaymentById(1L)).thenReturn(item);
        when(paymentService.getPaymentsByUser(1L)).thenReturn(List.of(item));
        when(paymentService.getPaymentById(999L)).thenThrow(new ResourceNotFoundException("Payment record not found with ID: 999"));

        mockMvc.perform(get("/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].transactionId").value("TXN-20261129-11112222"));

        mockMvc.perform(get("/payments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/payments/user/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].payerUserId").value(1));

        mockMvc.perform(get("/payments/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Payment record not found with ID: 999"));
    }
}
