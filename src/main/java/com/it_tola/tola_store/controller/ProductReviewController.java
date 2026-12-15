package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.data.MultipleResponse;
import com.it_tola.tola_store.dto.ProductRatingSummary;
import com.it_tola.tola_store.dto.request.ReviewCreateRequest;
import com.it_tola.tola_store.dto.request.ReviewReplyCreateRequest;
import com.it_tola.tola_store.dto.response.ReviewResponse;
import com.it_tola.tola_store.service.ProductReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("products/{productId}/reviews")
@RequiredArgsConstructor
public class ProductReviewController {

    private final ProductReviewService reviewService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<?> createOrUpdateReview(@PathVariable UUID productId, @Valid @RequestBody ReviewCreateRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {

        if (currentUser == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "success", false,
                            "status", 401,
                            "message", "Authentication required."
                    ));
        }

        User user = userRepository
                .findByEmail(currentUser.getUsername())
                .or(() -> userRepository.findByPhoneNumber(currentUser.getUsername()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Authenticated user not found: " + currentUser.getUsername()));

        ReviewCreateRequest scoped = new ReviewCreateRequest(
                productId,
                request.rating(),
                request.comment()
        );

        return ResponseEntity.ok(reviewService.createOrUpdateReview(user.getId(), scoped));
    }

    @GetMapping
    public ResponseEntity<MultipleResponse<ReviewResponse>> getReviews(@PathVariable UUID productId,
            Pageable pageable) {
        Page<ReviewResponse> reviews = reviewService.getReviewsForProduct(productId, pageable);
        return ResponseEntity.ok(MultipleResponse.success("",reviews));
    }

    @GetMapping("/summary")
    public ResponseEntity<ProductRatingSummary> getRatingSummary(@PathVariable UUID productId) {

        return ResponseEntity.ok(reviewService.getRatingSummary(productId));
    }

    @PostMapping("/{reviewId}/helpful")
    public ResponseEntity<?> voteHelpful(@PathVariable UUID productId, @PathVariable UUID reviewId,
            @RequestBody Map<String, Boolean> body, @AuthenticationPrincipal UserDetails currentUser) {

        if (currentUser == null) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "success", false,
                            "status", 401,
                            "message", "Authentication required."
                    ));
        }

        User user = userRepository
                .findByEmail(currentUser.getUsername())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Authenticated user not found: " + currentUser.getUsername()
                ));

        boolean helpful = body.getOrDefault("helpful", true);
        reviewService.voteHelpful(reviewId, user.getId(), helpful);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{reviewId}/replies")
    public ResponseEntity<?> replyToReview(@PathVariable UUID productId, @PathVariable UUID reviewId,
            @Valid @RequestBody ReviewReplyCreateRequest request,
            @AuthenticationPrincipal UserDetails currentUser) {
        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false, "status", 401, "message", "Authentication required."));
        }

        User user = userRepository.findByEmail(currentUser.getUsername())
                .or(() -> userRepository.findByPhoneNumber(currentUser.getUsername()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Authenticated user not found: " + currentUser.getUsername()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.addReply(productId, reviewId, user.getId(), request.comment()));
    }
}
