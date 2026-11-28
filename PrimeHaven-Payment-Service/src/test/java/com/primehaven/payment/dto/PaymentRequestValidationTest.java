package com.primehaven.payment.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PaymentRequest Bean Validation Tests")
class PaymentRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {"UPI", "upi", "CREDIT_CARD", "DEBIT_CARD", "NET_BANKING"})
    @DisplayName("accepts all supported payment methods")
    void shouldAcceptValidPaymentRequests(String method) {
        PaymentRequest req = new PaymentRequest(1L, 1L, "user@gmail.com", "Sudheeshna", new BigDecimal("50000"), method);
        Set<ConstraintViolation<PaymentRequest>> violations = validator.validate(req);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("rejects invalid email, non-positive IDs, zero amount, and unsupported payment method")
    void shouldRejectInvalidFields() {
        PaymentRequest invalid = new PaymentRequest(
                0L,
                -5L,
                "not-an-email",
                "",
                new BigDecimal("0.50"),
                "CRYPTO_COIN"
        );

        Set<ConstraintViolation<PaymentRequest>> violations = validator.validate(invalid);

        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("propertyId", "payerUserId", "payerEmail", "payerName", "amount", "paymentMethod");
    }
}
