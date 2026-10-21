package com.tola.rupp.kh.store.SkinCareStore.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "phone is required")
    private String phoneNumber;

    @NotBlank
    private String password;
}
