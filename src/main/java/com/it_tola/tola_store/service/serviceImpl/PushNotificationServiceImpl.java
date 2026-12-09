package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.PushSubscriptionRepository;
import com.it_tola.tola_store.common.entity.PushSubscriptionEntity;
import com.it_tola.tola_store.dto.SubscriptionDto;
import com.it_tola.tola_store.service.PushNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PushNotificationServiceImpl implements PushNotificationService {

    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final PushService pushService; // inject the @Bean directly, not WebPushConfig itself
    @Value("${vapid.public.key}")
    private String publicKey;

    @Override
    public String getPublicKey() {
        return publicKey;
    }

    @Override
    public void subscribe(SubscriptionDto dto) {
        pushSubscriptionRepository.findByEndpoint(dto.getEndpoint()).ifPresentOrElse(
                existing -> log.info("Subscription already exists: {}", existing.getEndpoint()),
                () -> {
                    PushSubscriptionEntity entity = new PushSubscriptionEntity();
                    entity.setEndpoint(dto.getEndpoint());
                    entity.setP256dh(dto.getKeys().getP256dh());
                    entity.setAuth(dto.getKeys().getAuth());
                    pushSubscriptionRepository.save(entity);
                    log.info("Saved new push subscription: {}", entity.getEndpoint());
                }
        );
    }

    @Override
    public void unsubscribe(String endpoint) {
        pushSubscriptionRepository.findByEndpoint(endpoint)
                .ifPresent(pushSubscriptionRepository::delete);
    }

    @Override
    public String sendToAll(String message) {
        List<PushSubscriptionEntity> subscriptions = pushSubscriptionRepository.findAll();

        if (subscriptions.isEmpty()) {
            return "No subscribers yet.";
        }

        String payload = """
                {"title":"SkinCareStore","body":"%s"}
                """.formatted(message.replace("\"", "\\\""));

        int sent = 0;
        int removed = 0;

        for (PushSubscriptionEntity sub : subscriptions) {
            try {
                Subscription subscription = new Subscription(
                        sub.getEndpoint(),
                        new Subscription.Keys(sub.getP256dh(), sub.getAuth())
                );
                Notification notification = new Notification(
                        subscription,
                        payload
                );
                var response = pushService.send(notification);
                int status = response.getStatusLine().getStatusCode();

                if (status == 404 || status == 410) {
                    pushSubscriptionRepository.delete(sub);
                    removed++;
                } else {
                    sent++;
                }
            } catch (Exception e) {
                log.error("Failed to send push to {}", sub.getEndpoint(), e);
            }
        }

        return "Sent: " + sent + ", removed stale: " + removed;
    }
}