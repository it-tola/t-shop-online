package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmailOtpRequest {

    @NotBlank
    @Email(message = "Must be a valid email address")
    @JsonAlias({"email", "username", "login", "phoneNumber", "phone"})
    private String email;
}

