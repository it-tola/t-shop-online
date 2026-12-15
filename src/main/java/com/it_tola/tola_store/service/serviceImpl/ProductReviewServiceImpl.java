package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.ProductReviewMapper;
import com.it_tola.tola_store.Repository.ProductRepository;
import com.it_tola.tola_store.Repository.ProductReviewHelpfulVoteRepository;
import com.it_tola.tola_store.Repository.ProductReviewRepository;
import com.it_tola.tola_store.Repository.ProductReviewReplyRepository;
import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.ProductReview;
import com.it_tola.tola_store.common.entity.ProductReviewHelpfulVote;
import com.it_tola.tola_store.common.entity.ProductReviewReply;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.common.enums.ReviewStatus;
import com.it_tola.tola_store.dto.ProductRatingSummary;
import com.it_tola.tola_store.dto.request.ReviewCreateRequest;
import com.it_tola.tola_store.dto.response.ReviewResponse;
import com.it_tola.tola_store.dto.response.ReviewReplyResponse;
import com.it_tola.tola_store.service.ProductReviewService;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@ToString
@RequiredArgsConstructor
public class ProductReviewServiceImpl implements ProductReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductReviewReplyRepository replyRepository;
    private final ProductReviewHelpfulVoteRepository voteRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ProductReviewMapper reviewMapper;

    @Override
    @Transactional
    public ReviewResponse createOrUpdateReview(UUID userId, ReviewCreateRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + request.productId()));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        ProductReview review = reviewRepository.findByProduct_IdAndUser_Id(request.productId(), userId)
                .map(existing -> {
                    reviewMapper.updateEntityFromRequest(request, existing);
                    return existing;
                })
                .orElseGet(() -> {
                    ProductReview created = reviewMapper.toEntity(request);
                    created.setProduct(product);
                    created.setUser(user);
                    created.setIsActive(true);
                    return created;
                });

        ProductReview saved = reviewRepository.save(review);
        return toResponseWithHelpfulCount(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> getReviewsForProduct(UUID productId, Pageable pageable) {
        return reviewRepository
                .findByProduct_IdAndStatus(productId, ReviewStatus.PUBLISHED, pageable)
                .map(this::toResponseWithHelpfulCount);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductRatingSummary getRatingSummary(UUID productId) {
        var rows = reviewRepository.findRatingDistribution(productId);

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int star = 5; star >= 1; star--) {
            distribution.put(star, 0L);
        }
        long total = 0;
        double weightedSum = 0;

        for (var row : rows) {
            int star = row.getRating();
            long count = row.getCount();
            distribution.put(star, count);
            total += count;
            weightedSum += star * count;
        }

        double average = total == 0 ? 0.0 : weightedSum / total;
        return new ProductRatingSummary(Math.round(average * 10) / 10.0, total, distribution);
    }

    @Override
    @Transactional
    public void voteHelpful(UUID reviewId, UUID userId, boolean helpful) {
        if (voteRepository.existsByReview_IdAndUser_Id(reviewId, userId)) {
            throw new IllegalStateException("User has already voted on this review");
        }
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found: " + reviewId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        voteRepository.save(ProductReviewHelpfulVote.builder()
                .review(review)
                .user(user)
                .helpful(helpful)
                .build());
    }

    @Override
    @Transactional
    public ReviewReplyResponse addReply(UUID productId, UUID reviewId, UUID userId, String comment) {
        ProductReview review = reviewRepository.findById(reviewId)
                .filter(found -> found.getProduct().getId().equals(productId))
                .orElseThrow(() -> new IllegalArgumentException("Review not found for product: " + reviewId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        ProductReviewReply newReply = ProductReviewReply.builder()
                .review(review)
                .user(user)
                .comment(comment.trim())
                .build();
        newReply.setIsActive(true);
        ProductReviewReply reply = replyRepository.save(newReply);
        return toReplyResponse(reply);
    }

    private ReviewResponse toResponseWithHelpfulCount(ProductReview review) {
        long helpfulCount = voteRepository.countByReview_IdAndHelpfulTrue(review.getId());
        ReviewResponse response = reviewMapper.toResponse(review, helpfulCount);
        var replies = replyRepository.findByReview_IdOrderByCreatedAtAsc(review.getId())
                .stream().map(this::toReplyResponse).toList();
        return new ReviewResponse(response.id(), response.productId(), response.userDisplayName(),
                response.rating(), response.comment(), response.verifiedPurchase(), response.helpfulCount(),
                response.createdAt(), replies);
    }

    private ReviewReplyResponse toReplyResponse(ProductReviewReply reply) {
        return new ReviewReplyResponse(reply.getId(), reply.getReview().getId(),
                reply.getUser().getUsername(), reply.getComment(), reply.getCreatedAt());
    }
}
