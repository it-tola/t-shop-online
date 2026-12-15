package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.request.SendSupportMessageRequest;
import com.it_tola.tola_store.dto.SupportMessageResponse;
import com.it_tola.tola_store.dto.response.ChatResponse;

import java.util.List;
import java.util.UUID;

public interface SupportChatService {

    // called by a CUSTOMER — opens a new ticket or continues their existing one
    SupportMessageResponse sendUserMessage(SendSupportMessageRequest request);

    // called by an ADMIN — first reply claims the ticket, later replies require ownership
    SupportMessageResponse sendAdminReply(SendSupportMessageRequest request);

    // shared queue: unclaimed tickets, visible to every admin
    List<ChatResponse.SupportConversationResponse> getOpenQueue();

    // an individual admin's own claimed tickets
    List<ChatResponse.SupportConversationResponse> getMyClaimedTickets();

    // buyer: fetch their own active conversation (or null if none yet)
    ChatResponse.SupportConversationResponse getMyConversation();

    // full message history for one conversation (requester or assigned admin only)
    List<SupportMessageResponse> getMessages(UUID conversationId);

    // Resolve the signaling username for the other authorized chat participant.
    String getCallPeerLogin(UUID conversationId);
}
