package com.primehaven.visit.repository;

import com.primehaven.visit.model.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VisitRepository extends JpaRepository<Visit, Long> {

    List<Visit> findByUsername(String username);

    List<Visit> findByUserId(Long userId);

    List<Visit> findByPropertyId(Long propertyId);
}
