package com.tola.rupp.kh.store.SkinCareStore.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import javax.annotation.Nonnull;

@Data

public class RegisterRequest {

    public RegisterRequest(){

    }
    @Email
    @NotBlank(message = "email is required")
    private String email;

    @NotBlank(message = "pphone is required")
    private String phoneNumber;

    @NotBlank
    private String password;

    @NotBlank(message = "name is required")
    @NotEmpty
    @Nonnull
    private String firstName;

    private String lastName;

    private String role;

    @NotBlank
    private String gender;

}
