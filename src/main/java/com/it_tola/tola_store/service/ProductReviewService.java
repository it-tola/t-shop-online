package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.ProductRatingSummary;
import com.it_tola.tola_store.dto.request.ReviewCreateRequest;
import com.it_tola.tola_store.dto.response.ReviewResponse;
import com.it_tola.tola_store.dto.response.ReviewReplyResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProductReviewService {

    ReviewResponse createOrUpdateReview(UUID userId, ReviewCreateRequest request);

    Page<ReviewResponse> getReviewsForProduct(UUID productId, Pageable pageable);

    ProductRatingSummary getRatingSummary(UUID productId);

    void voteHelpful(UUID reviewId, UUID userId, boolean helpful);

    ReviewReplyResponse addReply(UUID productId, UUID reviewId, UUID userId, String comment);

}
