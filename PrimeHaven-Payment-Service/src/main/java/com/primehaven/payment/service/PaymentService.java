package com.primehaven.payment.service;

import com.primehaven.payment.dto.PaymentRequest;
import com.primehaven.payment.dto.PaymentResponse;
import com.primehaven.payment.exception.ResourceNotFoundException;
import com.primehaven.payment.model.Payment;
import com.primehaven.payment.repository.PaymentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final EmailNotificationService emailNotificationService;

    public PaymentService(PaymentRepository paymentRepository, EmailNotificationService emailNotificationService) {
        this.paymentRepository = paymentRepository;
        this.emailNotificationService = emailNotificationService;
    }

    public PaymentResponse processPayment(PaymentRequest request) {
        // 1. Generate unique realistic transaction ID: TXN-YYYYMMDD-XXXX
        String datePrefix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String transactionId = "TXN-" + datePrefix + "-" + randomSuffix;

        // 2. Persist payment record
        Payment payment = new Payment(
                transactionId,
                request.getPropertyId(),
                request.getPayerUserId(),
                request.getPayerEmail(),
                request.getPayerName(),
                request.getAmount(),
                request.getPaymentMethod().toUpperCase(),
                "SUCCESS",
                LocalDateTime.now()
        );

        Payment saved = paymentRepository.save(payment);

        // 3. Send automated confirmation email
        boolean emailSent = emailNotificationService.sendPaymentReceiptEmail(saved);

        // 4. Return response
        return new PaymentResponse(
                saved.getId(),
                saved.getTransactionId(),
                saved.getPropertyId(),
                saved.getPayerUserId(),
                saved.getPayerEmail(),
                saved.getPayerName(),
                saved.getAmount(),
                saved.getPaymentMethod(),
                saved.getPaymentStatus(),
                saved.getPaymentDate(),
                "Payment processed successfully. Email confirmation sent to " + saved.getPayerEmail(),
                emailSent
        );
    }

    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found with ID: " + id));
        return mapToResponse(payment);
    }

    public PaymentResponse getPaymentByTransactionId(String transactionId) {
        Payment payment = paymentRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found with Transaction ID: " + transactionId));
        return mapToResponse(payment);
    }

    public List<PaymentResponse> getPaymentsByUser(Long userId) {
        return paymentRepository.findByPayerUserId(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getTransactionId(),
                payment.getPropertyId(),
                payment.getPayerUserId(),
                payment.getPayerEmail(),
                payment.getPayerName(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getPaymentDate(),
                "Payment record retrieved",
                true
        );
    }
}
