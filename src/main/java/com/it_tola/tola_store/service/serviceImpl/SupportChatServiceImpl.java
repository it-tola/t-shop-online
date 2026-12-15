//package com.it_tola.tola_store.service.serviceImpl;
//
//import com.it_tola.tola_store.Mapper.tola_store.SupportConversationMapper;
//import com.it_tola.tola_store.Mapper.tola_store.SupportMessageMapper;
//import com.it_tola.tola_store.Repository.tola_store.SupportConversationRepository;
//import com.it_tola.tola_store.Repository.tola_store.SupportMessageRepository;
//import com.it_tola.tola_store.Repository.tola_store.UserRepository;
//import com.it_tola.tola_store.entity.common.tola_store.SupportConversation;
//import com.it_tola.tola_store.entity.common.tola_store.SupportMessage;
//import com.it_tola.tola_store.entity.common.tola_store.User;
//import com.it_tola.tola_store.enums.common.tola_store.SupportStatus;
//import com.it_tola.tola_store.request.dto.tola_store.SendSupportMessageRequest;
//import com.it_tola.tola_store.dto.tola_store.SupportMessageResponse;
//import com.it_tola.tola_store.response.dto.tola_store.ChatResponse;
//import com.it_tola.tola_store.service.tola_store.SupportChatService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.dao.DataIntegrityViolationException;
//import org.springframework.messaging.simp.SimpMessagingTemplate;
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.UUID;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class SupportChatServiceImpl implements SupportChatService {
//
//    private final SupportConversationRepository conversationRepository;
//    private final SupportMessageRepository messageRepository;
//    private final UserRepository userRepository;
//    private final SimpMessagingTemplate messagingTemplate;
//    private final SupportMessageMapper messageMapper;
//    private final SupportConversationMapper conversationMapper;
//
//    @Override
//    @Transactional
//    public SupportMessageResponse sendUserMessage(SendSupportMessageRequest request) {
//
//        User requester = getCurrentUser();
//        SupportConversation conversation = getOrCreateConversation(requester);
//
//        SupportMessage message = saveMessage(conversation, requester, request.getMessage());
//        SupportMessageResponse response = messageMapper.toResponse(message);
//
//        if (conversation.getAssignedAdmin() != null) {
//            messagingTemplate.convertAndSend(
//                    "/topic/support/admin/" + conversation.getAssignedAdmin().getId(),
//                    response
//            );
//        } else {
//            messagingTemplate.convertAndSend("/topic/support/queue", conversationMapper.toResponse(conversation));
//        }
//
//        return response;
//    }
//
//    @Override
//    @Transactional
//    public SupportMessageResponse sendAdminReply(SendSupportMessageRequest request) {
//
//        User admin = getCurrentUser();
//
//        if (request.getConversationId() == null) {
//            throw new RuntimeException("conversationId is required for an admin reply");
//        }
//
//        SupportConversation conversation = conversationRepository
//                .findById(request.getConversationId())
//                .orElseThrow(() -> new RuntimeException(
//                        "Conversation not found: " + request.getConversationId()));
//
//        if (conversation.getAssignedAdmin() == null) {
//            int updated = conversationRepository.tryClaim(
//                    conversation.getConversationId(),
//                    admin,
//                    SupportStatus.CLAIMED,
//                    LocalDateTime.now()
//            );
//
//            if (updated == 0) {
//                throw new RuntimeException(
//                        "This ticket was just claimed by another admin. Refresh your queue.");
//            }
//
//            conversation = conversationRepository
//                    .findById(conversation.getConversationId())
//                    .orElseThrow();
//
//            messagingTemplate.convertAndSend(
//                    "/topic/support/queue/" + conversation.getConversationId(),
//                    conversationMapper.toResponse(conversation)
//            );
//
//        } else if (!conversation.getAssignedAdmin().getId().equals(admin.getId())) {
//            throw new RuntimeException(
//                    "This ticket is already claimed by " + conversation.getAssignedAdmin().getId());
//        }
//
//        if (conversation.getStatus() == SupportStatus.CLOSED) {
//            conversation.setStatus(SupportStatus.CLAIMED);
//        }
//
//        SupportMessage message = saveMessage(conversation, admin, request.getMessage());
//        SupportMessageResponse response = messageMapper.toResponse(message);
//
//        messagingTemplate.convertAndSend(
//                "/topic/support/user/" + conversation.getRequester().getId(),
//                response);
//        return response;
//    }
//
//    @Override
//    @Transactional
//    public List<ChatResponse.SupportConversationResponse> getOpenQueue() {
//        return conversationRepository.findByStatusOrderByCreatedAtAsc(SupportStatus.OPEN)
//                .stream()
//                .map(conversationMapper::toResponse)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public List<ChatResponse.SupportConversationResponse> getMyClaimedTickets() {
//        User admin = getCurrentUser();
//        return conversationRepository
//                .findByAssignedAdminIdAndStatusOrderByLastMessageAtDesc(admin.getId(), SupportStatus.CLAIMED)
//                .stream()
//                .map(conversationMapper::toResponse)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public ChatResponse.SupportConversationResponse getMyConversation() {
//        User requester = getCurrentUser();
//        return conversationRepository
//                .findFirstByRequesterIdAndStatusNotOrderByCreatedAtDesc(requester.getId(), SupportStatus.CLOSED)
//                .map(conversationMapper::toResponse)
//                .orElse(null);
//    }
//
//    @Override
//    @Transactional(readOnly = true)
//    public List<SupportMessageResponse> getMessages(UUID conversationId) {
//        User currentUser = getCurrentUser();
//
//        SupportConversation conversation = conversationRepository
//                .findById(conversationId)
//                .orElseThrow(() -> new RuntimeException("Conversation not found: " + conversationId));
//
//        boolean isRequester = conversation.getRequester().getId().equals(currentUser.getId());
//        boolean isAdmin = currentUser.getRole().name().equals("ROLE_ADMIN");
//
//        if (!isRequester && !isAdmin) {
//            throw new RuntimeException("Not authorized to view this conversation");
//        }
//
//        return messageRepository.findByConversationConversationIdOrderByCreatedAtAsc(conversationId)
//                .stream()
//                .map(messageMapper::toResponse)
//                .collect(Collectors.toList());
//    }
//
//    // ---- helpers ----
//
//    private SupportConversation getOrCreateConversation(User requester) {
//        return conversationRepository
//                .findFirstByRequesterIdAndStatusNotOrderByCreatedAtDesc(requester.getId(), SupportStatus.CLOSED)
//                .orElseGet(() -> {
//                    try {
//                        SupportConversation c = new SupportConversation();
//                        c.setRequester(requester);
//                        c.setStatus(SupportStatus.OPEN);
//                        c.setCreatedAt(LocalDateTime.now());
//                        return conversationRepository.saveAndFlush(c);
//                    } catch (DataIntegrityViolationException e) {
//                        // another concurrent request won the race — reload the one it created
//                        return conversationRepository
//                                .findFirstByRequesterIdAndStatusNotOrderByCreatedAtDesc(requester.getId(), SupportStatus.CLOSED)
//                                .orElseThrow(() -> e);
//                    }
//                });
//    }
//
//    private SupportMessage saveMessage(SupportConversation conversation, User sender, String text) {
//        SupportMessage message = new SupportMessage();
//        message.setConversation(conversation);
//        message.setSender(sender);
//        message.setMessage(text);
//        message.setCreatedAt(LocalDateTime.now());
//        messageRepository.save(message);
//
//        conversation.setLastMessage(text);
//        conversation.setLastMessageAt(message.getCreatedAt());
//        conversationRepository.save(conversation);
//
//        return message;
//    }
//
//    private User getCurrentUser() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (authentication == null) {
//            throw new RuntimeException("Authentication is null");
//        }
//        String login = authentication.getName();
//
//        return userRepository.findByPhoneNumber(login)
//                .or(() -> userRepository.findByEmail(login))
//                .orElseThrow(() -> new RuntimeException("User not found: " + login));
//    }
//}


package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.SupportConversationMapper;
import com.it_tola.tola_store.Mapper.SupportMessageMapper;
import com.it_tola.tola_store.Repository.SupportConversationRepository;
import com.it_tola.tola_store.Repository.SupportMessageRepository;
import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.SupportConversation;
import com.it_tola.tola_store.common.entity.SupportMessage;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.common.enums.SupportStatus;
import com.it_tola.tola_store.dto.SupportMessageResponse;
import com.it_tola.tola_store.dto.request.SendSupportMessageRequest;
import com.it_tola.tola_store.dto.response.ChatResponse;
import com.it_tola.tola_store.event.SupportPushEvent;
import com.it_tola.tola_store.service.SupportChatService;
import com.it_tola.tola_store.specification.SupportConversationSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SupportChatServiceImpl implements SupportChatService {

    private final SupportConversationRepository conversationRepository;
    private final SupportMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher publisher;
    private final SupportMessageMapper messageMapper;
    private final SupportConversationMapper conversationMapper;

    // ---------------------------------------------------------------
    // CUSTOMER sends a message
    // ---------------------------------------------------------------
    @Override
    @Transactional
    public SupportMessageResponse sendUserMessage(SendSupportMessageRequest request) {

        User requester = getCurrentUser();
        SupportConversation conversation = getOrCreateConversation(requester);

        SupportMessage message = saveMessage(conversation, requester, request.getMessage());
        SupportMessageResponse response = messageMapper.toResponse(message);

        if (conversation.getAssignedAdmin() != null) {
            push("/topic/support/admin/" + conversation.getAssignedAdmin().getId(), response);
        } else {
            push("/topic/support/queue", conversationMapper.toResponse(conversation));
        }
        // echo to the customer's other tabs/devices
        push("/topic/support/user/" + requester.getId(), response);

        return response;
    }

    // ---------------------------------------------------------------
    // ADMIN replies (first reply claims the ticket)
    // ---------------------------------------------------------------
    @Override
    @Transactional
    public SupportMessageResponse sendAdminReply(SendSupportMessageRequest request) {

        User admin = getCurrentUser();
        requireSupportChatAccess(admin);

        if (request.getConversationId() == null) {
            throw new RuntimeException("conversationId is required for an admin reply");
        }

        SupportConversation conversation = conversationRepository
                .findById(request.getConversationId())
                .orElseThrow(() -> new RuntimeException(
                        "Conversation not found: " + request.getConversationId()));

        if (conversation.getAssignedAdmin() == null) {
            int updated = conversationRepository.tryClaim(
                    conversation.getConversationId(),
                    admin,
                    SupportStatus.CLAIMED,
                    LocalDateTime.now()
            );

            if (updated == 0) {
                throw new RuntimeException(
                        "This ticket was just claimed by another admin. Refresh your queue.");
            }

            conversation = conversationRepository
                    .findById(conversation.getConversationId())
                    .orElseThrow();

            push("/topic/support/queue", conversationMapper.toResponse(conversation));

        } else if (!conversation.getAssignedAdmin().getId().equals(admin.getId())) {
            throw new RuntimeException(
                    "This ticket is already claimed by " + conversation.getAssignedAdmin().getId());
        }

        if (conversation.getStatus() == SupportStatus.CLOSED) {
            conversation.setStatus(SupportStatus.CLAIMED);
        }

        SupportMessage message = saveMessage(conversation, admin, request.getMessage());
        SupportMessageResponse response = messageMapper.toResponse(message);

        push("/topic/support/user/" + conversation.getRequester().getId(), response);
        // echo to the admin's other tabs
        push("/topic/support/admin/" + admin.getId(), response);

        return response;
    }

    // ---------------------------------------------------------------
    // Queries
    // ---------------------------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public List<ChatResponse.SupportConversationResponse> getOpenQueue() {
        requireSupportChatAccess(getCurrentUser());
        Specification<SupportConversation> spec =
                SupportConversationSpecs.hasStatus(SupportStatus.OPEN);

        return conversationRepository
                .findAll(spec, Sort.by(Sort.Direction.ASC, "createdAt"))
                .stream()
                .map(conversationMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatResponse.SupportConversationResponse> getMyClaimedTickets() {
        User admin = getCurrentUser();
        requireSupportChatAccess(admin);

        Specification<SupportConversation> spec = Specification
                .where(SupportConversationSpecs.assignedAdminIs(admin.getId()))
                .and(SupportConversationSpecs.hasStatus(SupportStatus.CLAIMED));

        return conversationRepository
                .findAll(spec, Sort.by(Sort.Direction.DESC, "lastMessageAt"))
                .stream()
                .map(conversationMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ChatResponse.SupportConversationResponse getMyConversation() {
        User requester = getCurrentUser();
        return findActiveConversation(requester.getId())
                .map(conversationMapper::toResponse)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportMessageResponse> getMessages(UUID conversationId) {
        User currentUser = getCurrentUser();

        SupportConversation conversation = conversationRepository
                .findById(conversationId)
                .orElseThrow(() -> new RuntimeException("Conversation not found: " + conversationId));

        boolean isRequester = conversation.getRequester().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole().name().equals("ROLE_ADMIN")
                && currentUser.isSupportChatEnabled();

        if (!isRequester && !isAdmin) {
            throw new RuntimeException("Not authorized to view this conversation");
        }

        return messageRepository.findByConversationConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(messageMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public String getCallPeerLogin(UUID conversationId) {
        User currentUser = getCurrentUser();
        SupportConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found."));

        if (conversation.getStatus() == SupportStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This support conversation is closed.");
        }

        boolean isRequester = conversation.getRequester().getId().equals(currentUser.getId());
        boolean isSupportAdmin = currentUser.getRole() != null
                && currentUser.getRole().name().equals("ROLE_ADMIN")
                && currentUser.isSupportChatEnabled();
        if (!isRequester && !isSupportAdmin) {
            throw new AccessDeniedException("Not authorized to call participants in this conversation.");
        }

        User peer;
        if (isRequester) {
            peer = conversation.getAssignedAdmin();
            if (peer == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No support admin is assigned to this conversation yet.");
            }
        } else {
            User assignedAdmin = conversation.getAssignedAdmin();
            if (assignedAdmin != null && !assignedAdmin.getId().equals(currentUser.getId())) {
                throw new AccessDeniedException("This conversation is assigned to another support admin.");
            }
            peer = conversation.getRequester();
        }

        return peer.getUsername();
    }

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------
    private void push(String destination, Object payload) {
        publisher.publishEvent(new SupportPushEvent(destination, payload));
    }

    private Optional<SupportConversation> findActiveConversation(UUID requesterId) {
        Specification<SupportConversation> spec = Specification
                .where(SupportConversationSpecs.requesterIs(requesterId))
                .and(SupportConversationSpecs.statusNot(SupportStatus.CLOSED));

        return conversationRepository
                .findAll(spec, PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "createdAt")))
                .stream()
                .findFirst();
    }

    private SupportConversation getOrCreateConversation(User requester) {
        return findActiveConversation(requester.getId())
                .orElseGet(() -> {
                    try {
                        SupportConversation c = new SupportConversation();
                        c.setRequester(requester);
                        c.setStatus(SupportStatus.OPEN);
                        c.setCreatedAt(LocalDateTime.now());
                        return conversationRepository.saveAndFlush(c);
                    } catch (DataIntegrityViolationException e) {
                        // a concurrent request created it first, so reload that one
                        return findActiveConversation(requester.getId())
                                .orElseThrow(() -> e);
                    }
                });
    }

    private SupportMessage saveMessage(SupportConversation conversation, User sender, String text) {
        SupportMessage message = new SupportMessage();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setMessage(text);
        message.setCreatedAt(LocalDateTime.now());
        messageRepository.save(message);

        conversation.setLastMessage(text);
        conversation.setLastMessageAt(message.getCreatedAt());
        conversationRepository.save(conversation);

        return message;
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new RuntimeException("Authentication is null");
        }
        String login = authentication.getName();

        return userRepository.findByPhoneNumber(login)
                .or(() -> userRepository.findByEmail(login))
                .orElseThrow(() -> new RuntimeException("User not found: " + login));
    }

    private void requireSupportChatAccess(User user) {
        if (user.getRole() == null || user.getRole().name().equals("ROLE_ADMIN") == false
                || !user.isSupportChatEnabled()) {
            throw new AccessDeniedException("Support chat access is disabled for this admin.");
        }
    }
}
