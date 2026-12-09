package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.Favorite;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, UUID> , JpaSpecificationExecutor<Favorite> {

    @EntityGraph(attributePaths = {"product", "user"})
    Page<Favorite> findByIsActiveTrue(Pageable pageable);

    long countByIsActiveTrue();
}
