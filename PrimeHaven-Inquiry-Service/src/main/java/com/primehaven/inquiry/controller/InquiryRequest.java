package com.primehaven.inquiry.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class InquiryRequest {

    @NotNull(message = "Property ID is required")
    @Positive(message = "Property ID must be a positive number")
    private Long propertyId;

    private Long userId;

    @NotBlank(message = "Inquiry message is required")
    private String message;

    public InquiryRequest() {
    }

    public InquiryRequest(Long propertyId, Long userId, String message) {
        this.propertyId = propertyId;
        this.userId = userId;
        this.message = message;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
