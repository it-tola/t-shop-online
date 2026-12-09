package com.it_tola.tola_store.security;

import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.security.jwt.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    // TODO: import and use your real JWT service class and method name
    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor acc =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (acc == null || acc.getCommand() == null) return message;

        if (StompCommand.CONNECT.equals(acc.getCommand())) {
            String header = acc.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ")) {
                throw new MessageDeliveryException("Missing token");
            }
            String login = jwtService.extractUsername(header.substring(7));
            User user = findUser(login);

            var auth = new UsernamePasswordAuthenticationToken(
                    login, null,
                    List.of(new SimpleGrantedAuthority(user.getRole().name())));
            acc.setUser(auth);
        }

        if (StompCommand.SUBSCRIBE.equals(acc.getCommand())) {
            Principal principal = acc.getUser();
            if (principal == null) throw new MessageDeliveryException("Unauthenticated");

            String dest = acc.getDestination();
            User user = findUser(principal.getName());
            boolean isAdmin = user.getRole().name().equals("ROLE_ADMIN");

            if (dest != null && dest.startsWith("/topic/support/user/")) {
                if (!dest.equals("/topic/support/user/" + user.getId()))
                    throw new MessageDeliveryException("Forbidden");
            } else if (dest != null && dest.startsWith("/topic/support/admin/")) {
                if (!isAdmin || !user.isSupportChatEnabled()
                        || !dest.equals("/topic/support/admin/" + user.getId()))
                    throw new MessageDeliveryException("Forbidden");
            } else if (dest != null && dest.startsWith("/topic/support/queue")) {
                if (!isAdmin || !user.isSupportChatEnabled())
                    throw new MessageDeliveryException("Forbidden");
            }
        }
        return message;
    }

    private User findUser(String login) {
        return userRepository.findByPhoneNumber(login)
                .or(() -> userRepository.findByEmail(login))
                .orElseThrow(() -> new MessageDeliveryException("User not found"));
    }
}
