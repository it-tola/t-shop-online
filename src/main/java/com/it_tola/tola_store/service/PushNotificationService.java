package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.SubscriptionDto;

public interface PushNotificationService {

    /** Returns the VAPID public key the frontend needs to create a subscription. */
    String getPublicKey();

    /** Persists a new browser subscription (no-op if it already exists). */
    void subscribe(SubscriptionDto dto);

    /** Removes a subscription, e.g. when the user disables notifications. */
    void unsubscribe(String endpoint);

    /**
     * Sends a notification to every stored subscription.
     * Returns a human-readable summary (sent count / stale-removed count).
     */
    String sendToAll(String message);
}
