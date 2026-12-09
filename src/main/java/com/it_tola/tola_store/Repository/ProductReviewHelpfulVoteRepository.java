package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.ProductReviewHelpfulVote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProductReviewHelpfulVoteRepository extends JpaRepository<ProductReviewHelpfulVote, UUID> {

    long countByReview_IdAndHelpfulTrue(UUID reviewId);

    boolean existsByReview_IdAndUser_Id(UUID reviewId, UUID userId);
}