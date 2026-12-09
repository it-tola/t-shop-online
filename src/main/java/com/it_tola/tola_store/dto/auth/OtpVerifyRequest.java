package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OtpVerifyRequest {

    @NotBlank
    @JsonAlias({"phoneNumber", "phone", "phone_number", "email", "username", "login"})
    private String phoneNumber;

    @NotBlank
    @JsonAlias({"otp", "code", "token", "verificationCode", "otpCode"})
    private String code;

    @JsonAlias({"deviceName", "device", "device_name"})
    private String deviceName;
}
