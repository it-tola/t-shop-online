package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.PushSubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PushSubscriptionRepository extends JpaRepository<PushSubscriptionEntity , UUID> {
    Optional<PushSubscriptionEntity> findByEndpoint(String endpoint);
}
