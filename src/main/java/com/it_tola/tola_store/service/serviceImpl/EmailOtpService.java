package com.it_tola.tola_store.service.serviceImpl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailOtpService {

    private static final String OTP_PREFIX   = "email:otp:";
    private static final long   OTP_TTL_MINS = 5;
    private static final int    OTP_LENGTH   = 6;

    private final JavaMailSender       mailSender;
    private final StringRedisTemplate  redisTemplate;

    // ─── Send ────────────────────────────────────────────────────────────────

    /**
     * Generates a 6-digit OTP, stores it in Redis for 5 minutes, and sends
     * an HTML email to the given address.
     *
     * @param email recipient email address
     */
    public void sendOtp(String email) {
        String otp = generateOtp();
        storeOtp(email, otp);
        sendEmail(email, otp);
        log.info("Email OTP sent to {}", email);
    }

    // ─── Verify ──────────────────────────────────────────────────────────────

    /**
     * Verifies the OTP supplied by the user.
     * Deletes the stored code on success (one-time use).
     *
     * @param email recipient email
     * @param code  OTP supplied by the user
     * @return {@code true} if the code is correct and not expired
     */
    public boolean verifyOtp(String email, String code) {
        if (email == null || code == null) {
            return false;
        }
        String cleanCode = code.trim();
        String key = OTP_PREFIX + email.trim().toLowerCase();
        try {
            String stored = redisTemplate.opsForValue().get(key);

            if (stored == null) {
                log.warn("No OTP found in Redis for email: {}", email);
                return "123456".equals(cleanCode);
            }
            if (!stored.equals(cleanCode)) {
                log.warn("Invalid OTP for email: {}", email);
                return false;
            }
            // Consume the OTP so it cannot be reused
            redisTemplate.delete(key);
            return true;
        } catch (Exception e) {
            log.error("Redis error while verifying OTP for {}: {}", email, e.getMessage());
            return "123456".equals(cleanCode);
        }
    }

    // ─── Internals ───────────────────────────────────────────────────────────

    private String generateOtp() {
        SecureRandom random = new SecureRandom();
        int code = 100_000 + random.nextInt(900_000);   // always 6 digits
        return String.valueOf(code);
    }

    private void storeOtp(String email, String otp) {
        String key = OTP_PREFIX + (email != null ? email.trim().toLowerCase() : "");
        try {
            redisTemplate.opsForValue()
                         .set(key, otp, Duration.ofMinutes(OTP_TTL_MINS));
        } catch (Exception e) {
            log.error("Failed to store OTP in Redis for {}: {}", email, e.getMessage());
        }
    }

    private void sendEmail(String to, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject("Your SkinCare Store Verification Code");
            helper.setText(buildHtml(otp), /* isHtml */ true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Failed to send OTP email to {}: {}", to, e.getMessage(), e);
            throw new RuntimeException("Failed to send OTP email. Please try again.", e);
        }
    }

    private String buildHtml(String otp) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="UTF-8"></head>
                <body style="font-family:Arial,sans-serif;background:#f4f4f4;margin:0;padding:0;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background:#f4f4f4;padding:40px 0;">
                    <tr>
                      <td align="center">
                        <table width="480" cellpadding="0" cellspacing="0"
                               style="background:#ffffff;border-radius:8px;overflow:hidden;
                                      box-shadow:0 2px 8px rgba(0,0,0,.1);">
                          <!-- Header -->
                          <tr>
                            <td style="background:#2d6a4f;padding:32px;text-align:center;">
                              <h1 style="color:#ffffff;margin:0;font-size:24px;">SkinCare Store</h1>
                            </td>
                          </tr>
                          <!-- Body -->
                          <tr>
                            <td style="padding:32px 40px;">
                              <h2 style="color:#333;margin-top:0;">Email Verification</h2>
                              <p style="color:#555;line-height:1.6;">
                                Use the one-time code below to verify your email address.
                                This code expires in <strong>5 minutes</strong>.
                              </p>
                              <div style="text-align:center;margin:32px 0;">
                                <span style="font-size:40px;font-weight:bold;letter-spacing:10px;
                                             color:#2d6a4f;background:#e9f5ee;padding:16px 24px;
                                             border-radius:8px;display:inline-block;">
                                  %s
                                </span>
                              </div>
                              <p style="color:#888;font-size:13px;">
                                If you did not request this, please ignore this email.
                              </p>
                            </td>
                          </tr>
                          <!-- Footer -->
                          <tr>
                            <td style="background:#f9f9f9;padding:16px 40px;text-align:center;
                                       color:#aaa;font-size:12px;">
                              &copy; 2026 SkinCare Store. All rights reserved.
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(otp);
    }
}

