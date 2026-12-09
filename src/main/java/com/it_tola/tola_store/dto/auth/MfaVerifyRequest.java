package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class MfaVerifyRequest {

    @NotBlank(message = "MFA session token is required")
    @JsonAlias({"mfaSessionToken", "sessionToken", "token", "session_token"})
    private String mfaSessionToken;

    @NotBlank(message = "Verification code is required")
    @JsonAlias({"code", "otp", "verificationCode", "otpCode"})
    private String code;

    @JsonAlias({"deviceName", "device", "device_name"})
    private String deviceName;
}

