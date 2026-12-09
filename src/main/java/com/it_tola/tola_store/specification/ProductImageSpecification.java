package com.it_tola.tola_store.specification;

import com.it_tola.tola_store.common.entity.Colour;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.ProductImage;
import com.it_tola.tola_store.dto.request.ProductFilterRequest;
import jakarta.persistence.criteria.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

@Data
@RequiredArgsConstructor
public final class ProductImageSpecification {

    public static Specification<Product> withFilter(ProductFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter == null) {
                return cb.conjunction();
            }

            if (filter.getName() != null && !filter.getName().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + filter.getName().toLowerCase() + "%"));
            }

            if (filter.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), filter.getCategoryId()));
            }

            if (filter.getBrandId() != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), filter.getBrandId()));
            }

            if (filter.getColourId() != null) {
                // ManyToMany join - needs distinct to avoid row duplication
                Join<Product, Colour> colourJoin = root.join("colours", JoinType.INNER);
                predicates.add(cb.equal(colourJoin.get("id"), filter.getColourId()));
                query.distinct(true);
            }

            if (filter.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("salePrice"), filter.getMinPrice()));
            }

            if (filter.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("salePrice"), filter.getMaxPrice()));
            }

            if (Boolean.TRUE.equals(filter.getInStockOnly())) {
                predicates.add(cb.greaterThan(root.get("availableStock"), 0));
            }

            // ---- Core "filter by image" logic ----
            if (filter.getHasImage() != null) {
                Predicate hasThumbnail = cb.and(
                        cb.isNotNull(root.get("thumbnail")),
                        cb.notEqual(root.get("thumbnail"), "")
                );

                Subquery<Long> imageCountSubquery = query.subquery(Long.class);
                Root<ProductImage> imageRoot = imageCountSubquery.from(ProductImage.class);
                imageCountSubquery.select(cb.count(imageRoot))
                        .where(cb.equal(imageRoot.get("product"), root));
                Predicate hasGalleryImage = cb.greaterThan(imageCountSubquery, 0L);

                if (Boolean.TRUE.equals(filter.getHasImage())) {
                    predicates.add(cb.or(hasThumbnail, hasGalleryImage));
                } else {
                    predicates.add(cb.and(cb.not(hasThumbnail), cb.not(hasGalleryImage)));
                }
            }

            if (filter.getMinImageCount() != null) {
                Subquery<Long> minCountSubquery = query.subquery(Long.class);
                Root<ProductImage> imageRoot2 = minCountSubquery.from(ProductImage.class);
                minCountSubquery.select(cb.count(imageRoot2))
                        .where(cb.equal(imageRoot2.get("product"), root));
                predicates.add(cb.greaterThanOrEqualTo(minCountSubquery, filter.getMinImageCount().longValue()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}