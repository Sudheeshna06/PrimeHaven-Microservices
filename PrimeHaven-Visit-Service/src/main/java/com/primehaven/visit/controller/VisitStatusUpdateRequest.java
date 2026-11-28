package com.primehaven.visit.controller;

import jakarta.validation.constraints.NotBlank;

public class VisitStatusUpdateRequest {

    @NotBlank(message = "Status is required (e.g. CONFIRMED, CANCELLED, COMPLETED)")
    private String status;

    private String notes;

    public VisitStatusUpdateRequest() {
    }

    public VisitStatusUpdateRequest(String status, String notes) {
        this.status = status;
        this.notes = notes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
