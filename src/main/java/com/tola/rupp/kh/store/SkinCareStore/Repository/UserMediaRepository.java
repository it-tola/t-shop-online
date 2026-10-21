package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.UserMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserMediaRepository extends JpaRepository<UserMedia, UUID> {

    Optional<UserMedia> findFirstByUserIdOrderByUpdatedAtDesc(UUID userId);

}
