package com.primehaven.visit.controller;

import com.primehaven.visit.model.Visit;
import com.primehaven.visit.service.VisitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/visits")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @PostMapping
    public ResponseEntity<Visit> addVisit(
            @Valid @RequestBody VisitRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        Visit created = visitService.addVisit(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Visit>> getVisits(Authentication authentication) {
        if (isAdmin(authentication)) {
            return ResponseEntity.ok(visitService.getAllVisits());
        }
        String username = authentication != null ? authentication.getName() : "";
        return ResponseEntity.ok(visitService.getVisitsByUsername(username));
    }

    @GetMapping("/my")
    public ResponseEntity<List<Visit>> getMyVisits(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        return ResponseEntity.ok(visitService.getVisitsByUsername(username));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Visit> getVisitById(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        Visit visit = visitService.getVisitById(id, username, isAdmin(authentication));
        return ResponseEntity.ok(visit);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Visit> updateVisit(
            @PathVariable Long id,
            @Valid @RequestBody VisitRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        Visit updated = visitService.updateVisit(id, request, username, isAdmin(authentication));
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Visit> updateVisitStatus(
            @PathVariable Long id,
            @Valid @RequestBody VisitStatusUpdateRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        Visit updated = visitService.updateVisitStatus(id, request, username, isAdmin(authentication));
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVisit(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        visitService.deleteVisit(id, username, isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }
}
