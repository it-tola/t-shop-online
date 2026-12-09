package com.it_tola.tola_store.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class MessageResponse {

    private UUID messageId;

    private UUID senderId;

    private String senderName;

    private String message;

    private Boolean isRead;

    private LocalDateTime createdAt;

}