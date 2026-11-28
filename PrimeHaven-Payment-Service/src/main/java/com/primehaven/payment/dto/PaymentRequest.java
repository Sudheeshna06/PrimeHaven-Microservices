package com.primehaven.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class PaymentRequest {

    @NotNull(message = "Property ID is required")
    private Long propertyId;

    @NotNull(message = "Payer user ID is required")
    private Long payerUserId;

    @NotBlank(message = "Payer email is required")
    @Email(message = "Invalid email format")
    private String payerEmail;

    @NotBlank(message = "Payer name is required")
    private String payerName;

    @NotNull(message = "Payment amount is required")
    @DecimalMin(value = "1.0", message = "Amount must be at least 1.0")
    private BigDecimal amount;

    @NotBlank(message = "Payment method is required (e.g. CREDIT_CARD, UPI, NET_BANKING)")
    private String paymentMethod;

    public PaymentRequest() {
    }

    public PaymentRequest(Long propertyId, Long payerUserId, String payerEmail, String payerName,
                          BigDecimal amount, String paymentMethod) {
        this.propertyId = propertyId;
        this.payerUserId = payerUserId;
        this.payerEmail = payerEmail;
        this.payerName = payerName;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public Long getPayerUserId() {
        return payerUserId;
    }

    public void setPayerUserId(Long payerUserId) {
        this.payerUserId = payerUserId;
    }

    public String getPayerEmail() {
        return payerEmail;
    }

    public void setPayerEmail(String payerEmail) {
        this.payerEmail = payerEmail;
    }

    public String getPayerName() {
        return payerName;
    }

    public void setPayerName(String payerName) {
        this.payerName = payerName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
