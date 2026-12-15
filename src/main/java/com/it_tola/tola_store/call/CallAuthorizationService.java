package com.it_tola.tola_store.call;

import com.it_tola.tola_store.Repository.SupportConversationRepository;
import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.common.enums.SupportStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CallAuthorizationService {
    private final UserRepository userRepository;
    private final SupportConversationRepository conversationRepository;

    public boolean canStartCall(String callerLogin, String recipientLogin) {
        Optional<User> callerResult = findUser(callerLogin);
        Optional<User> recipientResult = findUser(recipientLogin);
        if (callerResult.isEmpty() || recipientResult.isEmpty()) return false;

        User caller = callerResult.get();
        User recipient = recipientResult.get();
        if (isSupportAdmin(caller) && !isSupportAdmin(recipient)) {
            return conversationRepository.existsByRequesterIdAndAssignedAdminIdAndStatusNot(
                    recipient.getId(), caller.getId(), SupportStatus.CLOSED)
                    || conversationRepository.existsByRequesterIdAndAssignedAdminIsNullAndStatusNot(
                    recipient.getId(), SupportStatus.CLOSED);
        }
        if (!isSupportAdmin(caller) && isSupportAdmin(recipient)) {
            return conversationRepository.existsByRequesterIdAndAssignedAdminIdAndStatusNot(
                    caller.getId(), recipient.getId(), SupportStatus.CLOSED);
        }
        return false;
    }

    private Optional<User> findUser(String login) {
        if (login == null || login.isBlank()) return Optional.empty();
        return userRepository.findByPhoneNumber(login).or(() -> userRepository.findByEmail(login));
    }

    private boolean isSupportAdmin(User user) {
        return user.getRole() != null && user.getRole().name().equals("ROLE_ADMIN")
                && user.isSupportChatEnabled();
    }
}
