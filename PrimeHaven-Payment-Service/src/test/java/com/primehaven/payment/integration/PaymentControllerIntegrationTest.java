package com.primehaven.payment.integration;

import com.primehaven.payment.model.Payment;
import com.primehaven.payment.repository.PaymentRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Payment Service End-to-End Integration Tests")
class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @BeforeEach
    void cleanDb() {
        paymentRepository.deleteAll();
        when(javaMailSender.createMimeMessage())
                .thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
    }

    @Test
    @DisplayName("E2E: processes payment -> saves to H2 DB -> sends HTML email -> retrieves via GET endpoints")
    void endToEndPaymentProcessingAndRetrieval() throws Exception {
        String payload = """
                {
                  "propertyId": 1,
                  "payerUserId": 10,
                  "payerEmail": "2400032271cse1@gmail.com",
                  "payerName": "Sudheeshna",
                  "amount": 50000.00,
                  "paymentMethod": "upi"
                }
                """;

        MvcResult result = mockMvc.perform(post("/payments/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionId", matchesPattern("^TXN-\\d{8}-[A-Z0-9]{8}$")))
                .andExpect(jsonPath("$.paymentMethod").value("UPI"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.emailNotificationSent").value(true))
                .andReturn();

        List<Payment> savedPayments = paymentRepository.findAll();
        assertThat(savedPayments).hasSize(1);
        Payment persisted = savedPayments.get(0);
        assertThat(persisted.getPayerEmail()).isEqualTo("2400032271cse1@gmail.com");
        assertThat(result.getResponse().getContentAsString()).contains(persisted.getTransactionId());
        verify(javaMailSender, times(1)).send(any(MimeMessage.class));

        // Verify GET by ID, GET by transactionId, and GET by userId against live H2 data
        mockMvc.perform(get("/payments/{id}", persisted.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value(persisted.getTransactionId()));

        mockMvc.perform(get("/payments/transaction/{txnId}", persisted.getTransactionId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payerName").value("Sudheeshna"));

        mockMvc.perform(get("/payments/user/{userId}", 10L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("still records payment in DB and returns emailNotificationSent=false when SMTP throws")
    void endToEndGracefulFallbackWhenSmtpUnavailable() throws Exception {
        doThrow(new MailSendException("Connection timed out"))
                .when(javaMailSender).send(any(MimeMessage.class));

        String payload = """
                {
                  "propertyId": 2,
                  "payerUserId": 20,
                  "payerEmail": "buyer@primehaven.com",
                  "payerName": "Test Buyer",
                  "amount": 25000.00,
                  "paymentMethod": "CREDIT_CARD"
                }
                """;

        mockMvc.perform(post("/payments/process")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.emailNotificationSent").value(false));

        List<Payment> buyerPayments = paymentRepository.findByPayerUserId(20L);
        assertThat(buyerPayments).hasSize(1);
        assertThat(buyerPayments.get(0).isEmailNotificationSent()).isFalse();

        mockMvc.perform(get("/payments/{id}", buyerPayments.get(0).getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailNotificationSent").value(false));
    }
}
