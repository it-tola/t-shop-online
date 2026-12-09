package com.it_tola.tola_store.dto.request;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class SendSupportMessageRequest {

    private UUID conversationId;

    private String message;
}