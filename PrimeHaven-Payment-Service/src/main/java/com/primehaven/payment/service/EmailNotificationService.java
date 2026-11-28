package com.primehaven.payment.service;

import com.primehaven.payment.model.Payment;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class EmailNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean sendPaymentReceiptEmail(Payment payment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail, "PrimeHaven Real Estate");
            helper.setTo(payment.getPayerEmail());
            helper.setSubject("Payment Receipt - " + payment.getTransactionId() + " [PrimeHaven]");

            String formattedDate = payment.getPaymentDate()
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));

            // Build HTML using string concatenation - avoids % format issues
            String htmlContent = "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
                    + "<style>"
                    + "body{font-family:Arial,sans-serif;background:#f0f4f8;padding:20px;margin:0;}"
                    + ".wrap{max-width:600px;margin:0 auto;background:#ffffff;border-radius:10px;overflow:hidden;border:1px solid #ddd;}"
                    + ".header{background:#1e3a8a;color:#fff;padding:30px 24px;text-align:center;}"
                    + ".header h1{margin:0;font-size:22px;letter-spacing:1px;}"
                    + ".header p{margin:6px 0 0;font-size:13px;opacity:0.85;}"
                    + ".badge{display:inline-block;background:#10b981;color:#fff;padding:5px 16px;border-radius:20px;font-size:13px;font-weight:bold;margin-top:10px;}"
                    + ".body{padding:28px;color:#1e293b;}"
                    + ".table{width:100%;border-collapse:collapse;margin:20px 0;background:#f8fafc;border-radius:8px;overflow:hidden;}"
                    + ".table td{padding:10px 14px;font-size:14px;border-bottom:1px solid #e2e8f0;}"
                    + ".table td:first-child{color:#64748b;font-weight:500;width:40%;}"
                    + ".table td:last-child{font-weight:600;color:#0f172a;}"
                    + ".table tr:last-child td{border-bottom:none;font-size:17px;color:#1e3a8a;font-weight:700;}"
                    + ".footer{background:#f8fafc;padding:14px;text-align:center;font-size:12px;color:#94a3b8;border-top:1px solid #e2e8f0;}"
                    + "</style></head><body>"
                    + "<div class='wrap'>"
                    + "<div class='header'>"
                    + "<h1>PrimeHaven Real Estate</h1>"
                    + "<p>Transaction Confirmation &amp; Receipt</p>"
                    + "<span class='badge'>&#10004; Payment Successful</span>"
                    + "</div>"
                    + "<div class='body'>"
                    + "<p>Dear <strong>" + payment.getPayerName() + "</strong>,</p>"
                    + "<p>Thank you! Your booking deposit has been processed successfully.</p>"
                    + "<table class='table'>"
                    + "<tr><td>Transaction ID</td><td>" + payment.getTransactionId() + "</td></tr>"
                    + "<tr><td>Property ID</td><td>#" + payment.getPropertyId() + "</td></tr>"
                    + "<tr><td>Payment Method</td><td>" + payment.getPaymentMethod() + "</td></tr>"
                    + "<tr><td>Date &amp; Time</td><td>" + formattedDate + "</td></tr>"
                    + "<tr><td>Status</td><td style='color:#10b981;'>COMPLETED</td></tr>"
                    + "<tr><td>Amount Paid</td><td>&#8377; " + payment.getAmount().toPlainString() + "</td></tr>"
                    + "</table>"
                    + "<p style='font-size:13px;color:#64748b;'>If you have any questions, our PrimeHaven team is available 24/7.</p>"
                    + "</div>"
                    + "<div class='footer'>&copy; 2026 PrimeHaven Real Estate Platform. All rights reserved.</div>"
                    + "</div>"
                    + "</body></html>";

            helper.setText(htmlContent, true);
            mailSender.send(message);
            logger.info("Email receipt sent successfully to {}", payment.getPayerEmail());
            return true;

        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", payment.getPayerEmail(), e.getMessage(), e);
            try {
                String errorLog = "TIMESTAMP: " + java.time.LocalDateTime.now() + "\n"
                        + "ERROR CLASS: " + e.getClass().getName() + "\n"
                        + "ERROR MSG: " + e.getMessage() + "\n"
                        + "CAUSE: " + (e.getCause() != null ? e.getCause().getClass().getName() + ": " + e.getCause().getMessage() : "None") + "\n"
                        + "ROOT CAUSE: " + (e.getCause() != null && e.getCause().getCause() != null ? e.getCause().getCause().getMessage() : "None") + "\n";
                java.nio.file.Files.writeString(java.nio.file.Path.of("D:/FSAD/SpringbootApps/email_error.txt"), errorLog);
            } catch (Exception ignored) {}
            logger.info("========== FALLBACK CONSOLE RECEIPT ==========");
            logger.info("To: {}", payment.getPayerEmail());
            logger.info("Txn ID: {}", payment.getTransactionId());
            logger.info("Amount: Rs. {}", payment.getAmount());
            logger.info("Status: {}", payment.getPaymentStatus());
            logger.info("================================================");
            return false;
        }
    }
}
