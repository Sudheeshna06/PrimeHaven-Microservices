package com.primehaven.visit.controller;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public class VisitRequest {

    @NotNull(message = "Property ID is required")
    @Positive(message = "Property ID must be a positive number")
    private Long propertyId;

    private Long userId;

    @NotNull(message = "Visit date is required")
    @FutureOrPresent(message = "Visit date cannot be in the past")
    private LocalDate visitDate;

    private String notes;

    public VisitRequest() {
    }

    public VisitRequest(Long propertyId, Long userId, LocalDate visitDate, String notes) {
        this.propertyId = propertyId;
        this.userId = userId;
        this.visitDate = visitDate;
        this.notes = notes;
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

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public void setVisitDate(LocalDate visitDate) {
        this.visitDate = visitDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
