package com.primehaven.payment.repository;

import com.primehaven.payment.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByTransactionId(String transactionId);
    List<Payment> findByPayerUserId(Long payerUserId);
    List<Payment> findByPropertyId(Long propertyId);
    List<Payment> findByPayerEmail(String payerEmail);
}
