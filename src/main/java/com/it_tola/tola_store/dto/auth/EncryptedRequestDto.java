package com.it_tola.tola_store.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.it_tola.tola_store.dto.EncryptedPayloadDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class EncryptedRequestDto {
    private EncryptedPayloadDto payload;
}

