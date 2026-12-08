package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface Addressrepository extends JpaRepository<Addresses, UUID> {

    List<Addresses> findByUser_IdAndIsActiveTrueOrderByCreatedAtDesc(UUID userId);

    List<Addresses> findByUser_IdOrderByCreatedAtDesc(UUID userId);

    Optional<Addresses> findByIdAndUser_Id(UUID id, UUID userId);

    Optional<Addresses> findByUser_IdAndIsDefaultTrueAndIsActiveTrue(UUID userId);

    @Query("select a from Addresses a where a.user.id in :userIds and a.isDefault = true")
    List<Addresses> findDefaultByUserIds(@Param("userIds") Collection<UUID> userIds);

    @Query("select a from Addresses a where a.user.id in :userIds and (a.isActive is null or a.isActive = true) order by a.createdAt desc")
    List<Addresses> findActiveByUserIds(@Param("userIds") Collection<UUID> userIds);

    long countByUser_IdAndIsActiveTrue(UUID userId);

    @Modifying
    @Query("UPDATE Addresses a SET a.isDefault = false WHERE a.user.id = :userId")
    void resetDefaultByUserId(@Param("userId") UUID userId);
}
