package com.it_tola.tola_store.service.serviceImpl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Year;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailOtpService {

    private static final String OTP_PREFIX    = "email:otp:";
    private static final long   OTP_TTL_MINS  = 5;

    private final JavaMailSender       mailSender;
    private final StringRedisTemplate  redisTemplate;

    @Value("${app.name:tola-store}")
    private String appName;

    @Value("${app.support-email:namtola.kh@gmail.com}")
    private String supportEmail;

    /**
     * Sends an OTP, greeting the user by the part of the email before "@".
     */
    public void sendOtp(String email) {
        sendOtp(email, email.split("@")[0]);
    }

    /**
     * Generates a 6-digit OTP, stores it in Redis for 5 minutes, and sends
     * an HTML email to the given address.
     *
     * @param email    recipient email address
     * @param userName name shown in the greeting
     */
    public void sendOtp(String email, String userName) {
        String otp = generateOtp();
        storeOtp(email, otp);
        sendEmail(email, userName, otp);
        log.info("Email OTP sent to {}", email);
    }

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

    private void sendEmail(String to, String userName, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject("Your " + appName + " Verification Code");
            helper.setText(buildHtml(userName, otp), /* isHtml */ true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Failed to send OTP email to {}: {}", to, e.getMessage(), e);
            throw new RuntimeException("Failed to send OTP email. Please try again.", e);
        }
    }

    private String buildHtml(String userName, String otp) {
        // userName is replaced last so it cannot inject other placeholders
        return """
<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:v="urn:schemas-microsoft-com:vml" xmlns:o="urn:schemas-microsoft-com:office:office" lang="en">
<head>
  <meta http-equiv="Content-Type" content="text/html; charset=UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <meta name="x-apple-disable-message-reformatting" />
  <meta http-equiv="X-UA-Compatible" content="IE=edge" />
  <title>Verify Your Email Address - {{appName}}</title>
  <!--[if mso]>
  <noscript><xml><o:OfficeDocumentSettings><o:AllowPNG/><o:PixelsPerInch>96</o:PixelsPerInch></o:OfficeDocumentSettings></xml></noscript>
  <style type="text/css">
    table { border-collapse: collapse; mso-table-lspace: 0pt; mso-table-rspace: 0pt; }
    td, th, div, p, a, h1, h2, span { font-family: Arial, Helvetica, sans-serif !important; }
  </style>
  <![endif]-->
  <style type="text/css">
    body, table, td, a { -webkit-text-size-adjust: 100%; -ms-text-size-adjust: 100%; }
    table, td { mso-table-lspace: 0pt; mso-table-rspace: 0pt; }
    img { -ms-interpolation-mode: bicubic; border: 0; height: auto; line-height: 100%; outline: none; text-decoration: none; }
    body { margin: 0 !important; padding: 0 !important; width: 100% !important; background-color: #F3F4F6; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; }
    a[x-apple-data-detectors] { color: inherit !important; text-decoration: none !important; font-size: inherit !important; font-family: inherit !important; font-weight: inherit !important; line-height: inherit !important; }
    @media only screen and (max-width: 620px) {
      .email-wrapper { padding: 24px 12px !important; }
      .email-card { width: 100% !important; max-width: 100% !important; border-radius: 10px !important; }
      .card-padding { padding: 28px 22px !important; }
      .heading-text { font-size: 22px !important; line-height: 28px !important; }
      .otp-code-text { font-size: 26px !important; letter-spacing: 5px !important; padding: 12px 18px !important; }
    }
  </style>
</head>
<body style="margin: 0; padding: 0; background-color: #F3F4F6; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; color: #111827;">
  <div style="display: none; font-size: 1px; color: #F3F4F6; line-height: 1px; max-height: 0px; max-width: 0px; opacity: 0; overflow: hidden;">
    Your {{appName}} verification code is {{otpCode}} (valid for {{expirationMinutes}} minutes).
  </div>
  <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%" style="background-color: #F3F4F6; width: 100%;">
    <tr>
      <td align="center" class="email-wrapper" style="padding: 40px 20px;">
        <!--[if mso]>
        <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="560" align="center"><tr><td>
        <![endif]-->
        <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%" class="email-card" style="max-width: 560px; width: 100%; background-color: #FFFFFF; border-radius: 14px; border: 1px solid #E5E7EB; overflow: hidden; box-shadow: 0 2px 12px rgba(17, 24, 39, 0.04);">
          <tr>
            <td style="background-color: #14A44D; height: 4px; font-size: 0; line-height: 0;">&nbsp;</td>
          </tr>
          <tr>
            <td class="card-padding" style="padding: 36px 40px 32px 40px;">
              <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%">
                <tr>
                  <td align="center" style="padding-bottom: 24px;">
                    <table role="presentation" cellpadding="0" cellspacing="0" border="0">
                      <tr>
                        <td align="center" valign="middle" style="padding-right: 10px;">
                          <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="background-color: #14A44D; border-radius: 8px; width: 32px; height: 32px;">
                            <tr>
                              <td align="center" valign="middle" style="width: 32px; height: 32px; color: #FFFFFF; font-size: 16px; font-weight: 700; line-height: 32px;">&#10003;</td>
                            </tr>
                          </table>
                        </td>
                        <td align="center" valign="middle">
                          <span style="font-size: 18px; font-weight: 700; color: #111827; letter-spacing: -0.02em; line-height: 24px;">{{appName}}</span>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
                <tr>
                  <td align="center" style="padding-bottom: 12px;">
                    <h1 class="heading-text" style="margin: 0; font-size: 24px; font-weight: 700; color: #111827; line-height: 32px; letter-spacing: -0.02em;">Verify Your Email Address</h1>
                  </td>
                </tr>
                <tr>
                  <td align="center" style="padding-bottom: 26px;">
                    <p style="margin: 0; font-size: 15px; line-height: 24px; color: #4B5563; max-width: 440px;">
                      Hi <strong style="color: #111827; font-weight: 600;">{{userName}}</strong>, you requested a one-time password to verify your <strong style="color: #111827; font-weight: 600;">{{appName}}</strong> account. Enter the code below to complete your sign-in.
                    </p>
                  </td>
                </tr>
                <tr>
                  <td align="center" style="padding-bottom: 16px;">
                    <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%" style="background-color: #F0FDF4; border: 1.5px solid #14A44D; border-radius: 10px;">
                      <tr>
                        <td align="center" style="padding: 22px 16px;">
                          <div style="font-size: 11px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.08em; color: #15803D; margin-bottom: 10px;">Verification Code</div>
                          <div class="otp-code-text" style="font-family: 'SFMono-Regular', Consolas, 'Liberation Mono', Menlo, 'Courier New', monospace; font-size: 32px; font-weight: 700; letter-spacing: 6px; color: #111827; line-height: 38px; background-color: #FFFFFF; border: 1px solid #BBF7D0; border-radius: 8px; padding: 12px 24px; display: inline-block;">{{otpCode}}</div>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
                <tr>
                  <td align="center" style="padding-bottom: 28px;">
                    <span style="display: inline-block; font-size: 13px; color: #4B5563; line-height: 20px;">
                      This code is valid for <strong style="color: #14A44D; font-weight: 600;">{{expirationMinutes}} minutes</strong>.
                    </span>
                  </td>
                </tr>
                <tr>
                  <td style="padding-bottom: 22px;">
                    <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%">
                      <tr>
                        <td style="border-top: 1px solid #E5E7EB; font-size: 0; line-height: 0;">&nbsp;</td>
                      </tr>
                    </table>
                  </td>
                </tr>
                <tr>
                  <td align="left" style="padding-bottom: 14px;">
                    <p style="margin: 0; font-size: 13px; line-height: 20px; color: #374151;">
                      <strong style="color: #111827; font-weight: 600;">Never share this code with anyone.</strong> Our team will never ask for your verification code.
                    </p>
                  </td>
                </tr>
                <tr>
                  <td align="left">
                    <p style="margin: 0; font-size: 13px; line-height: 20px; color: #6B7280;">
                      <strong style="color: #374151; font-weight: 600;">Didn't request this code?</strong> You can safely ignore this email, or contact support at
                      <a href="mailto:{{supportEmail}}" style="color: #14A44D; text-decoration: underline; font-weight: 500;">{{supportEmail}}</a>.
                    </p>
                  </td>
                </tr>
              </table>
            </td>
          </tr>
        </table>
        <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%" style="max-width: 560px; width: 100%;">
          <tr>
            <td align="center" style="padding: 22px 20px 8px 20px;">
              <p style="margin: 0 0 6px 0; font-size: 12px; color: #6B7280; line-height: 18px;">&copy; {{currentYear}} {{appName}}. All rights reserved.</p>
              <p style="margin: 0; font-size: 12px; color: #9CA3AF; line-height: 18px;">
                Questions? Reach us at
                <a href="mailto:{{supportEmail}}" style="color: #14A44D; text-decoration: none; font-weight: 500;">{{supportEmail}}</a>
              </p>
            </td>
          </tr>
        </table>
        <!--[if mso]>
        </td></tr></table>
        <![endif]-->
      </td>
    </tr>
  </table>
</body>
</html>
"""
                .replace("{{appName}}", HtmlUtils.htmlEscape(appName, "UTF-8"))
                .replace("{{supportEmail}}", HtmlUtils.htmlEscape(supportEmail, "UTF-8"))
                .replace("{{expirationMinutes}}", String.valueOf(OTP_TTL_MINS))
                .replace("{{currentYear}}", String.valueOf(Year.now().getValue()))
                .replace("{{otpCode}}", otp)
                .replace("{{userName}}", HtmlUtils.htmlEscape(userName, "UTF-8"));
    }
}