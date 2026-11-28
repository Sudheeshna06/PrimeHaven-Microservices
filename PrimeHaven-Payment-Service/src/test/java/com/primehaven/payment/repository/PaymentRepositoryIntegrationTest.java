package com.primehaven.payment.repository;

import com.primehaven.payment.model.Payment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@DisplayName("PaymentRepository JPA Integration Tests")
class PaymentRepositoryIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    @DisplayName("saves payment and queries by transactionId, payerUserId, propertyId, and email")
    void shouldPersistAndQueryPayments() {
        Payment p1 = paymentRepository.save(new Payment(
                "TXN-20261129-1111AAAA", 1L, 100L,
                "alice@primehaven.com", "Alice",
                new BigDecimal("50000.00"), "UPI", "SUCCESS", LocalDateTime.now()));
        paymentRepository.save(new Payment(
                "TXN-20261129-2222BBBB", 2L, 100L,
                "alice@primehaven.com", "Alice",
                new BigDecimal("25000.00"), "NET_BANKING", "SUCCESS", LocalDateTime.now()));

        Optional<Payment> byTxn = paymentRepository.findByTransactionId("TXN-20261129-1111AAAA");
        List<Payment> byUser = paymentRepository.findByPayerUserId(100L);
        List<Payment> byProperty = paymentRepository.findByPropertyId(2L);
        List<Payment> byEmail = paymentRepository.findByPayerEmail("alice@primehaven.com");

        assertThat(byTxn).isPresent();
        assertThat(byTxn.get().getId()).isEqualTo(p1.getId());
        assertThat(byUser).hasSize(2);
        assertThat(byProperty).hasSize(1);
        assertThat(byEmail).hasSize(2);
    }

    @Test
    @DisplayName("enforces unique constraint on transactionId")
    void shouldRejectDuplicateTransactionId() {
        paymentRepository.saveAndFlush(new Payment(
                "TXN-UNIQUE-0001", 1L, 10L,
                "bob@primehaven.com", "Bob",
                new BigDecimal("10000.00"), "UPI", "SUCCESS", LocalDateTime.now()));

        Payment duplicate = new Payment(
                "TXN-UNIQUE-0001", 2L, 11L,
                "other@primehaven.com", "Other",
                new BigDecimal("20000.00"), "UPI", "SUCCESS", LocalDateTime.now());

        assertThatThrownBy(() -> paymentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
