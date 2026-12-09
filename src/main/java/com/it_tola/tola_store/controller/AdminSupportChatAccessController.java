package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.enums.Role;
import com.it_tola.tola_store.dto.request.SupportChatAccessRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminSupportChatAccessController {

    private final UserRepository userRepository;

    @PatchMapping("/{userId}/support-chat-access")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional
    public Map<String, Object> updateSupportChatAccess(
            @PathVariable UUID userId,
            @Valid @RequestBody SupportChatAccessRequest request) {
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() != Role.ROLE_ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target user is not an admin");
        }
        user.setSupportChatEnabled(request.enabled());
        userRepository.save(user);
        return Map.of("userId", userId, "supportChatEnabled", user.isSupportChatEnabled());
    }
}
