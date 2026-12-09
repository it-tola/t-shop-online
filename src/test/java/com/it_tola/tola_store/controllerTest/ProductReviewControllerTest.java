package com.it_tola.tola_store.controllerTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.controller.ProductReviewController;
import com.it_tola.tola_store.dto.ProductRatingSummary;
import com.it_tola.tola_store.dto.request.ReviewCreateRequest;
import com.it_tola.tola_store.dto.response.ReviewResponse;
import com.it_tola.tola_store.service.ProductReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User.UserBuilder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ProductReviewControllerTest {

    @Mock
    private ProductReviewService reviewService;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ProductReviewController controller;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final UUID productId = UUID.randomUUID();
    private final UUID reviewId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    private UserDetails principal(String username) {
        UserBuilder builder =
                org.springframework.security.core.userdetails.User
                        .withUsername(username)
                        .password("password")
                        .authorities(Collections.emptyList());

        return builder.build();
    }

    private User domainUser(String email) {
        User user = new User();

        user.setId(userId);
        user.setEmail(email);

        return user;
    }

    @Test
    void createOrUpdateReview_authenticatedByEmail_delegatesToService() throws Exception {
        String email = "jane@example.com";
        User domainUser = domainUser(email);
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(domainUser));
        ReviewCreateRequest request = new ReviewCreateRequest(productId, (short) 5, "Great product");
        mockMvc.perform(post("/products/{productId}/reviews", productId)
                                .with(user(principal(email)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        verify(userRepository).findByEmail(email);
        verify(reviewService).createOrUpdateReview(
                eq(userId),
                any(ReviewCreateRequest.class)
        );
    }

    @Test
    void createOrUpdateReview_authenticatedByPhoneFallback_delegatesToService() throws Exception {

        String phone = "0123456789";
        User domainUser = domainUser(null);
        when(userRepository.findByEmail(phone))
                .thenReturn(Optional.empty());

        when(userRepository.findByPhoneNumber(phone))
                .thenReturn(Optional.of(domainUser));

        ReviewCreateRequest request = new ReviewCreateRequest(productId, (short) 4, "Good");

        mockMvc.perform(post("/products/{productId}/reviews", productId)
                                .with(user(principal(phone)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        verify(userRepository).findByEmail(phone);
        verify(userRepository).findByPhoneNumber(phone);
        verify(reviewService).createOrUpdateReview(eq(userId), any(ReviewCreateRequest.class));
    }

    @Test
    void createOrUpdateReview_userNotFound_throwsIllegalArgumentException() {

        String email = "ghost@example.com";
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());
        when(userRepository.findByPhoneNumber(email))
                .thenReturn(Optional.empty());
        ReviewCreateRequest request = new ReviewCreateRequest(productId, (short) 5, "x");

        assertThrows(
                IllegalArgumentException.class,
                () -> controller.createOrUpdateReview(
                        productId,
                        request,
                        principal(email))
        );

        verify(userRepository).findByEmail(email);
        verify(userRepository).findByPhoneNumber(email);

        verifyNoInteractions(reviewService);
    }

    @Test
    void getReviews_returnsPagedResult() throws Exception {

        Page<ReviewResponse> page = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0);
        when(reviewService.getReviewsForProduct(eq(productId), any())).thenReturn(page);

        mockMvc.perform(get("/products/{productId}/reviews", productId))
                .andExpect(status().isOk());
        verify(reviewService).getReviewsForProduct(eq(productId), any());
    }

    @Test
    void getRatingSummary_returnsSummary() throws Exception {

        ProductRatingSummary summary = mock(ProductRatingSummary.class);
        when(reviewService.getRatingSummary(productId))
                .thenReturn(summary);
        mockMvc.perform(get("/products/{productId}/reviews/summary", productId))
                .andExpect(status().isOk());

        verify(reviewService)
                .getRatingSummary(productId);
    }

    @Test
    void voteHelpful_authenticated_returnsNoContent() throws Exception {

        String email = "jane@example.com";
        User domainUser = domainUser(email);
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(domainUser));
        Map<String, Boolean> body = Map.of("helpful", false);

        mockMvc.perform(post("/products/{productId}/reviews/{reviewId}/helpful",
                                productId,
                                reviewId)
                                .with(user(principal(email)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNoContent());
        verify(reviewService).voteHelpful(
                reviewId,
                userId,
                false
        );
    }

    @Test
    void voteHelpful_missingHelpfulField_defaultsToTrue() throws Exception {
        String email = "jane@example.com";

        User domainUser = domainUser(email);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(domainUser));

        mockMvc.perform(post(
                                "/products/{productId}/reviews/{reviewId}/helpful",
                                productId, reviewId)
                                .with(user(principal(email)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                )
                .andExpect(status().isNoContent());
        verify(reviewService).voteHelpful(
                reviewId,
                userId,
                true
        );
    }
}