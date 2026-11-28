package com.primehaven.inquiry.service;

import com.primehaven.inquiry.controller.InquiryRequest;
import com.primehaven.inquiry.exception.ResourceNotFoundException;
import com.primehaven.inquiry.model.Inquiry;
import com.primehaven.inquiry.repository.InquiryRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InquiryService {

    private final InquiryRepository inquiryRepository;

    public InquiryService(InquiryRepository inquiryRepository) {
        this.inquiryRepository = inquiryRepository;
    }

    public Inquiry addInquiry(InquiryRequest request, String username) {
        Inquiry inquiry = new Inquiry();
        inquiry.setPropertyId(request.getPropertyId());
        inquiry.setUserId(request.getUserId());
        inquiry.setUsername(username);
        inquiry.setMessage(request.getMessage());
        return inquiryRepository.save(inquiry);
    }

    public List<Inquiry> getAllInquiries() {
        return inquiryRepository.findAll();
    }

    public List<Inquiry> getInquiriesByUsername(String username) {
        return inquiryRepository.findByUsername(username);
    }

    public Inquiry getInquiryById(Long id, String username, boolean isAdmin) {
        Inquiry existing = inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry with ID " + id + " not found"));

        if (!isAdmin && !existing.getUsername().equalsIgnoreCase(username)) {
            throw new AccessDeniedException("You are not allowed to view inquiries submitted by other users");
        }

        return existing;
    }

    public Inquiry updateInquiry(Long id, InquiryRequest request, String username, boolean isAdmin) {
        Inquiry existing = getInquiryById(id, username, isAdmin);

        if (request.getMessage() != null && !request.getMessage().isBlank()) {
            existing.setMessage(request.getMessage());
        }
        if (request.getPropertyId() != null) {
            existing.setPropertyId(request.getPropertyId());
        }

        return inquiryRepository.save(existing);
    }

    public void deleteInquiry(Long id, String username, boolean isAdmin) {
        Inquiry existing = getInquiryById(id, username, isAdmin);
        inquiryRepository.delete(existing);
    }
}
