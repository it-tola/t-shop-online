package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.ProductReview;
import com.it_tola.tola_store.common.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, UUID> {

    Page<ProductReview> findByProduct_IdAndStatus(
            UUID productId, ReviewStatus status, Pageable pageable);

    Optional<ProductReview> findByProduct_IdAndUser_Id(UUID productId, UUID userId);

    @Query("""
        SELECT r.rating AS rating, COUNT(r) AS count
        FROM ProductReview r
        WHERE r.product.id = :productId AND r.status = 'PUBLISHED'
        GROUP BY r.rating
        """)
    List<RatingCountProjection> findRatingDistribution(@Param("productId") UUID productId);

    interface RatingCountProjection {
        Short getRating();
        Long getCount();
    }
}