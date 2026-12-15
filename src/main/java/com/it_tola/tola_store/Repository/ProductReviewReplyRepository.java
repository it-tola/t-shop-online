package com.it_tola.tola_store.Repository;

import com.it_tola.tola_store.common.entity.ProductReviewReply;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProductReviewReplyRepository extends JpaRepository<ProductReviewReply, UUID> {
    List<ProductReviewReply> findByReview_IdOrderByCreatedAtAsc(UUID reviewId);
}
