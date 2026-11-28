package com.primehaven.payment.service;

import com.primehaven.payment.model.Payment;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.format.DateTimeFormatter;

@Service
public class EmailNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final DateTimeFormatter RECEIPT_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /** Sends an HTML receipt email for the processed payment; falls back to console logging on SMTP failure. */
    public boolean sendPaymentReceiptEmail(Payment payment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(senderEmail, "PrimeHaven Real Estate");
            helper.setTo(payment.getPayerEmail());
            helper.setSubject("Payment Receipt - " + payment.getTransactionId() + " [PrimeHaven]");
            helper.setText(buildReceiptHtml(payment), true);

            mailSender.send(message);
            logger.info("Email receipt sent successfully to {}", payment.getPayerEmail());
            return true;
        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", payment.getPayerEmail(), e.getMessage());
            logger.info("FALLBACK CONSOLE RECEIPT | To={} | TxnId={} | Amount=Rs.{} | Status={}",
                    payment.getPayerEmail(), payment.getTransactionId(),
                    payment.getAmount(), payment.getPaymentStatus());
            return false;
        }
    }

    /** Builds an HTML-escaped receipt body from payment details. */
    public String buildReceiptHtml(Payment payment) {
        String safeName = HtmlUtils.htmlEscape(payment.getPayerName());
        String safeTxnId = HtmlUtils.htmlEscape(payment.getTransactionId());
        String safeMethod = HtmlUtils.htmlEscape(payment.getPaymentMethod());
        String formattedDate = payment.getPaymentDate().format(RECEIPT_DATE_FORMATTER);

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'>"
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
                + "<p>Dear <strong>" + safeName + "</strong>,</p>"
                + "<p>Thank you! Your booking deposit has been processed successfully.</p>"
                + "<table class='table'>"
                + "<tr><td>Transaction ID</td><td>" + safeTxnId + "</td></tr>"
                + "<tr><td>Property ID</td><td>#" + payment.getPropertyId() + "</td></tr>"
                + "<tr><td>Payment Method</td><td>" + safeMethod + "</td></tr>"
                + "<tr><td>Date &amp; Time</td><td>" + formattedDate + "</td></tr>"
                + "<tr><td>Status</td><td style='color:#10b981;'>COMPLETED</td></tr>"
                + "<tr><td>Amount Paid</td><td>&#8377; " + payment.getAmount().toPlainString() + "</td></tr>"
                + "</table>"
                + "<p style='font-size:13px;color:#64748b;'>If you have any questions, our PrimeHaven team is available 24/7.</p>"
                + "</div>"
                + "<div class='footer'>&copy; 2026 PrimeHaven Real Estate Platform. All rights reserved.</div>"
                + "</div>"
                + "</body></html>";
    }
}
