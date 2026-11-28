package com.primehaven.visit.service;

import com.primehaven.visit.controller.VisitRequest;
import com.primehaven.visit.controller.VisitStatusUpdateRequest;
import com.primehaven.visit.exception.ResourceNotFoundException;
import com.primehaven.visit.model.Visit;
import com.primehaven.visit.repository.VisitRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VisitService {

    private final VisitRepository visitRepository;

    public VisitService(VisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    public Visit addVisit(VisitRequest request, String username) {
        Visit visit = new Visit();
        visit.setPropertyId(request.getPropertyId());
        visit.setUserId(request.getUserId());
        visit.setUsername(username);
        visit.setVisitDate(request.getVisitDate());
        visit.setNotes(request.getNotes());
        visit.setStatus("REQUESTED");
        return visitRepository.save(visit);
    }

    public List<Visit> getAllVisits() {
        return visitRepository.findAll();
    }

    public List<Visit> getVisitsByUsername(String username) {
        return visitRepository.findByUsername(username);
    }

    public Visit getVisitById(Long id, String username, boolean isAdmin) {
        Visit existing = visitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Visit request with ID " + id + " not found"));

        if (!isAdmin && !existing.getUsername().equalsIgnoreCase(username)) {
            throw new AccessDeniedException("You are not allowed to view visits requested by other users");
        }

        return existing;
    }

    public Visit updateVisit(Long id, VisitRequest request, String username, boolean isAdmin) {
        Visit existing = getVisitById(id, username, isAdmin);

        if (request.getVisitDate() != null) {
            existing.setVisitDate(request.getVisitDate());
        }
        if (request.getNotes() != null) {
            existing.setNotes(request.getNotes());
        }
        if (request.getPropertyId() != null) {
            existing.setPropertyId(request.getPropertyId());
        }

        return visitRepository.save(existing);
    }

    public Visit updateVisitStatus(Long id, VisitStatusUpdateRequest request, String username, boolean isAdmin) {
        Visit existing = getVisitById(id, username, isAdmin);
        String targetStatus = request.getStatus().trim().toUpperCase();

        if (!isAdmin) {
            // Normal users can only cancel their own visit
            if (!"CANCELLED".equals(targetStatus)) {
                throw new AccessDeniedException("Users can only cancel their visit requests. Status updates such as CONFIRMED require ADMIN approval.");
            }
        }

        existing.setStatus(targetStatus);
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            existing.setNotes(request.getNotes());
        }

        return visitRepository.save(existing);
    }

    public void deleteVisit(Long id, String username, boolean isAdmin) {
        Visit existing = getVisitById(id, username, isAdmin);
        visitRepository.delete(existing);
    }
}
