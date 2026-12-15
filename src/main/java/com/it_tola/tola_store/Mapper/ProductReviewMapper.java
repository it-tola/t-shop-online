package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.ProductReview;
import com.it_tola.tola_store.dto.request.ReviewCreateRequest;
import com.it_tola.tola_store.dto.response.ReviewResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductReviewMapper {

    // Builder-based — inherited BaseEntity fields aren't buildable, so they can't be referenced here at all
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "verifiedPurchase", ignore = true)
    ProductReview toEntity(ReviewCreateRequest request);

    // Setter-based via @MappingTarget — inherited fields DO exist as targets, must be explicitly ignored
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "product", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "verifiedPurchase", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "isActive", ignore = true)
    void updateEntityFromRequest(ReviewCreateRequest request, @MappingTarget ProductReview review);

    @Mapping(target = "productId", source = "review.product.id")
    @Mapping(target = "userDisplayName", source = "review.user.username")
    @Mapping(target = "rating", source = "review.rating")
    @Mapping(target = "comment", source = "review.comment")
    @Mapping(target = "verifiedPurchase", source = "review.verifiedPurchase")
    @Mapping(target = "createdAt", source = "review.createdAt")
    @Mapping(target = "id", source = "review.id")
    @Mapping(target = "helpfulCount", source = "helpfulCount")
    @Mapping(target = "replies", ignore = true)
    ReviewResponse toResponse(ProductReview review, long helpfulCount);
}
