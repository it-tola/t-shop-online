package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginRequest {
    @NotBlank(message = "phone is required")
    @JsonAlias({"phone", "username", "email", "phone_number", "login", "user"})
    private String phoneNumber;

    @NotBlank(message = "password is required")
    @JsonAlias({"pass", "userPassword", "pwd"})
    private String password;

    @JsonAlias({"device_name", "device"})
    private String deviceName;

    @JsonAlias({"remember_me", "remember"})
    private Boolean rememberMe;
}
