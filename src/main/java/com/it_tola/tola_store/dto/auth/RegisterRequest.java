package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import javax.annotation.Nonnull;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RegisterRequest {

    public RegisterRequest(){

    }
    @Email
    @NotBlank(message = "email is required")
    @JsonAlias({"email", "userEmail", "mail"})
    private String email;

    @NotBlank(message = "phone is required")
    @JsonAlias({"phoneNumber", "phone", "phone_number", "telephone"})
    private String phoneNumber;

    @NotBlank
    private String password;

    @NotBlank(message = "name is required")
    @NotEmpty
    @Nonnull
    @JsonAlias({"firstName", "first_name", "name", "userName", "username"})
    private String firstName;

    @JsonAlias({"lastName", "last_name"})
    private String lastName;

    private String role;

    @NotBlank
    private String gender;

    @JsonAlias({"deviceName", "device", "device_name"})
    private String deviceName;

}
