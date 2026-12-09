package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmailOtpVerifyRequest {

    @NotBlank
    @Email(message = "Must be a valid email address")
    @JsonAlias({"email", "username", "login", "phoneNumber", "phone"})
    private String email;

    @NotBlank
    @Size(min = 6, max = 6, message = "OTP must be exactly 6 digits")
    @JsonAlias({"otp", "code", "token", "verificationCode", "otpCode"})
    private String code;

    @JsonAlias({"deviceName", "device", "device_name"})
    private String deviceName;
}

