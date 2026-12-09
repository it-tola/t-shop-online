package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.config.property.TwilioProperties;
import com.twilio.Twilio;
import com.twilio.rest.verify.v2.service.Verification;
import com.twilio.rest.verify.v2.service.VerificationCheck;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class TwilioOtpService {
    private static final String APPROVED_STATUS = "approved";
    
    private final Map<String, String> mockOtpStorage = new ConcurrentHashMap<>();

    private final TwilioProperties twilioProperties;

    public String sendOtp(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return null;
        }
        String cleanPhone = phoneNumber.trim();
        if (twilioProperties.isMockMode() || isTwilioNotConfigured()) {
            String mockOtp = String.valueOf((int)(Math.random() * 900000) + 100000);
            mockOtpStorage.put(cleanPhone, mockOtp);
            log.warn("TWILIO IS RUNNING IN MOCK MODE");
            log.warn("Verification code [{}] sent to phone number: {}", mockOtp, cleanPhone);
            return mockOtp;
        }
        initTwilio();
        Verification.creator(
                twilioProperties.getVerifyServiceSid(),
                cleanPhone,
                twilioProperties.getChannel()
        ).create();
        return null;
    }

    public boolean verifyOtp(String phoneNumber, String code) {
        if (phoneNumber == null || code == null) {
            return false;
        }
        String cleanPhone = phoneNumber.trim();
        String cleanCode = code.trim();
        if (twilioProperties.isMockMode() || isTwilioNotConfigured()) {
            String cachedOtp = mockOtpStorage.getOrDefault(cleanPhone, "123456");
            boolean isValid = cleanCode.equals(cachedOtp) || "123456".equals(cleanCode);
            log.warn("TWILIO IS RUNNING IN MOCK MODE - Verifying code [{}] for: {}. Result: {}", cleanCode, cleanPhone, isValid);
            log.warn("=================================================================");
            return isValid;
        }
        initTwilio();
        VerificationCheck verificationCheck = VerificationCheck.creator(twilioProperties.getVerifyServiceSid())
                .setTo(cleanPhone)
                .setCode(cleanCode)
                .create();
        return APPROVED_STATUS.equalsIgnoreCase(verificationCheck.getStatus());
    }

    private boolean isTwilioNotConfigured() {
        return !StringUtils.hasText(twilioProperties.getAccountSid())
                || !StringUtils.hasText(twilioProperties.getAuthToken())
                || !StringUtils.hasText(twilioProperties.getVerifyServiceSid());
    }

    private void initTwilio() {
        if (isTwilioNotConfigured()) {
            throw new IllegalStateException("Twilio Verify is not configured. Set TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN, and TWILIO_VERIFY_SERVICE_SID.");
        }
        Twilio.init(twilioProperties.getAccountSid(), twilioProperties.getAuthToken());
    }
}
