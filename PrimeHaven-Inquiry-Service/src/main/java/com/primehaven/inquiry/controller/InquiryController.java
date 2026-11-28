package com.primehaven.inquiry.controller;

import com.primehaven.inquiry.model.Inquiry;
import com.primehaven.inquiry.service.InquiryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inquiries")
public class InquiryController {

    private final InquiryService inquiryService;

    public InquiryController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @PostMapping
    public ResponseEntity<Inquiry> addInquiry(
            @Valid @RequestBody InquiryRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        Inquiry created = inquiryService.addInquiry(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<Inquiry>> getInquiries(Authentication authentication) {
        if (isAdmin(authentication)) {
            return ResponseEntity.ok(inquiryService.getAllInquiries());
        }
        String username = authentication != null ? authentication.getName() : "";
        return ResponseEntity.ok(inquiryService.getInquiriesByUsername(username));
    }

    @GetMapping("/my")
    public ResponseEntity<List<Inquiry>> getMyInquiries(Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        return ResponseEntity.ok(inquiryService.getInquiriesByUsername(username));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Inquiry> getInquiryById(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        Inquiry inquiry = inquiryService.getInquiryById(id, username, isAdmin(authentication));
        return ResponseEntity.ok(inquiry);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Inquiry> updateInquiry(
            @PathVariable Long id,
            @Valid @RequestBody InquiryRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        Inquiry updated = inquiryService.updateInquiry(id, request, username, isAdmin(authentication));
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInquiry(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "";
        inquiryService.deleteInquiry(id, username, isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }
}
