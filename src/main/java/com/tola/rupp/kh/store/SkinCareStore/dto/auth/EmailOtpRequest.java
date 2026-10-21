package com.tola.rupp.kh.store.SkinCareStore.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmailOtpRequest {
    @NotBlank
    @Email(message = "Must be a valid email address")
    private String email;
}

