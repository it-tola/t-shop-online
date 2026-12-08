package com.tola.rupp.kh.store.SkinCareStore.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressDto {

    private UUID id;

    private String recipientName;

    private String phoneNumber;

    @NotBlank(message = "Address cannot be blank")
    private String address;

    @Builder.Default
    private Boolean isDefault = false;

    @Builder.Default
    private Boolean isActive = true;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate createdAt;

    @JsonProperty("updatedAt")
    @JsonAlias({"uppdatedAt", "updated_at"})
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate updatedAt;

    private UUID userId;

    public LocalDate getUppdatedAt() {
        return updatedAt;
    }

    public void setUppdatedAt(LocalDate uppdatedAt) {
        this.updatedAt = uppdatedAt;
    }
}
