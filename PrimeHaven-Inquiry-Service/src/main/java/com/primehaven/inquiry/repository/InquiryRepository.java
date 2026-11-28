package com.primehaven.inquiry.repository;

import com.primehaven.inquiry.model.Inquiry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    List<Inquiry> findByUsername(String username);

    List<Inquiry> findByUserId(Long userId);

    List<Inquiry> findByPropertyId(Long propertyId);
}
