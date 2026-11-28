package com.primehaven.payment.service;

import com.primehaven.payment.dto.PaymentRequest;
import com.primehaven.payment.dto.PaymentResponse;
import com.primehaven.payment.exception.ResourceNotFoundException;
import com.primehaven.payment.model.Payment;
import com.primehaven.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentService Unit Tests")
class PaymentServiceUnitTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new PaymentRequest(
                10L,
                42L,
                "buyer@primehaven.com",
                "Sudheeshna",
                new BigDecimal("50000.00"),
                "upi"
        );
    }

    @Nested
    @DisplayName("processPayment()")
    class ProcessPaymentTests {

        @Test
        @DisplayName("persists normalized payment, sends email receipt, and returns emailNotificationSent=true")
        void shouldProcessPaymentAndSendEmailSuccessfully() {
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
                Payment saved = invocation.getArgument(0);
                saved.setId(1L);
                return saved;
            });
            when(emailNotificationService.sendPaymentReceiptEmail(any(Payment.class))).thenReturn(true);

            PaymentResponse response = paymentService.processPayment(validRequest);

            ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
            verify(paymentRepository, times(2)).save(paymentCaptor.capture());
            Payment persisted = paymentCaptor.getAllValues().get(1);

            assertThat(persisted.getTransactionId()).matches("^TXN-\\d{8}-[A-Z0-9]{8}$");
            assertThat(persisted.getPaymentMethod()).isEqualTo("UPI");
            assertThat(persisted.getPaymentStatus()).isEqualTo("SUCCESS");
            assertThat(persisted.getPropertyId()).isEqualTo(10L);
            assertThat(persisted.getPayerUserId()).isEqualTo(42L);
            assertThat(persisted.getAmount()).isEqualByComparingTo("50000.00");
            assertThat(persisted.isEmailNotificationSent()).isTrue();

            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getTransactionId()).isEqualTo(persisted.getTransactionId());
            assertThat(response.getPaymentStatus()).isEqualTo("SUCCESS");
            assertThat(response.isEmailNotificationSent()).isTrue();
            assertThat(response.getMessage()).contains("buyer@primehaven.com");

            verify(emailNotificationService, times(1)).sendPaymentReceiptEmail(persisted);
        }

        @Test
        @DisplayName("keeps payment persisted with emailNotificationSent=false when email notification returns false")
        void shouldReturnPaymentResponseWhenEmailFails() {
            when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
                Payment saved = invocation.getArgument(0);
                saved.setId(2L);
                return saved;
            });
            when(emailNotificationService.sendPaymentReceiptEmail(any(Payment.class))).thenReturn(false);

            PaymentResponse response = paymentService.processPayment(validRequest);

            assertThat(response.getId()).isEqualTo(2L);
            assertThat(response.getPaymentStatus()).isEqualTo("SUCCESS");
            assertThat(response.isEmailNotificationSent()).isFalse();
            assertThat(response.getMessage()).contains("Email delivery unavailable");
            verify(paymentRepository, times(2)).save(any(Payment.class));
        }
    }

    @Nested
    @DisplayName("Query Operations")
    class QueryTests {

        @Test
        @DisplayName("returns payment when found by ID or transactionId")
        void shouldReturnPaymentByIdAndTransactionId() {
            Payment payment = new Payment(
                    "TXN-20261129-ABC12345", 1L, 7L,
                    "user@primehaven.com", "Sudheeshna",
                    new BigDecimal("25000.00"), "CREDIT_CARD",
                    "SUCCESS", LocalDateTime.now()
            );
            payment.setId(99L);

            when(paymentRepository.findById(99L)).thenReturn(Optional.of(payment));
            when(paymentRepository.findByTransactionId("TXN-20261129-ABC12345")).thenReturn(Optional.of(payment));
            when(paymentRepository.findByPayerUserId(7L)).thenReturn(List.of(payment));

            assertThat(paymentService.getPaymentById(99L).getTransactionId()).isEqualTo("TXN-20261129-ABC12345");
            assertThat(paymentService.getPaymentByTransactionId("TXN-20261129-ABC12345").getId()).isEqualTo(99L);
            assertThat(paymentService.getPaymentsByUser(7L)).hasSize(1);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when payment ID or transactionId does not exist")
        void shouldThrowResourceNotFoundWhenMissing() {
            when(paymentRepository.findById(404L)).thenReturn(Optional.empty());
            when(paymentRepository.findByTransactionId("TXN-MISSING")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> paymentService.getPaymentById(404L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("404");

            assertThatThrownBy(() -> paymentService.getPaymentByTransactionId("TXN-MISSING"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("TXN-MISSING");
        }
    }
}
