package com.primehaven.payment.service;

import com.primehaven.payment.model.Payment;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailNotificationService Unit Tests")
class EmailNotificationServiceUnitTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailNotificationService emailService;
    private Payment samplePayment;

    @BeforeEach
    void setUp() {
        emailService = new EmailNotificationService(mailSender);
        ReflectionTestUtils.setField(emailService, "senderEmail", "noreply@primehaven.com");

        samplePayment = new Payment(
                "TXN-20261129-DEADBEEF",
                5L,
                12L,
                "customer@primehaven.com",
                "Sudheeshna",
                new BigDecimal("75000.00"),
                "UPI",
                "SUCCESS",
                LocalDateTime.of(2026, 11, 29, 10, 30)
        );
    }

    @Test
    @DisplayName("builds HTML receipt email with transaction details and sends via JavaMailSender")
    void shouldSendFormattedHtmlEmailSuccessfully() throws Exception {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        boolean sent = emailService.sendPaymentReceiptEmail(samplePayment);

        assertThat(sent).isTrue();
        verify(mailSender, times(1)).send(mimeMessage);
        assertThat(mimeMessage.getSubject()).isEqualTo("Payment Receipt - TXN-20261129-DEADBEEF [PrimeHaven]");
        assertThat(mimeMessage.getAllRecipients()[0].toString()).contains("customer@primehaven.com");
    }

    @Test
    @DisplayName("returns false gracefully without throwing when SMTP server fails")
    void shouldReturnFalseWhenSmtpFails() {
        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new MailSendException("SMTP timeout")).when(mailSender).send(any(MimeMessage.class));

        boolean sent = emailService.sendPaymentReceiptEmail(samplePayment);

        assertThat(sent).isFalse();
        verify(mailSender, times(1)).send(mimeMessage);
    }

    @Test
    @DisplayName("escapes HTML special characters in receipt content")
    void shouldEscapeHtmlInPayerName() {
        samplePayment.setPayerName("<script>alert(1)</script>");
        String html = emailService.buildReceiptHtml(samplePayment);
        assertThat(html).doesNotContain("<script>");
        assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
    }
}
