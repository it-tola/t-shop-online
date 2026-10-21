package com.tola.rupp.kh.store.SkinCareStore.specification;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Brand;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Category;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import jakarta.persistence.criteria.*;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

@RequiredArgsConstructor
public class ProductSpecification implements Specification<Product> {

    private final String search;
    @Override
    public Predicate toPredicate(@NonNull Root<Product> root,@NonNull CriteriaQuery<?> query,@NonNull CriteriaBuilder cb) {

        if (search == null || search.isBlank()) {
            return cb.conjunction();
        }

        String[] words = search.trim()
                .toLowerCase()
                .split("\\s+");

        Join<Product, Brand> brand = root.join("brand", JoinType.LEFT);

        Join<Product, Category> category = root.join("category", JoinType.LEFT);

        List<Predicate> wordPredicates = new ArrayList<>();
        for (String word : words) {
            String keyword = "%" + word + "%";
            Predicate name = cb.like(cb.lower(root.get("name")), keyword);

            Predicate description = cb.like(cb.lower(root.get("description")), keyword);

            Predicate brandName = cb.like(cb.lower(brand.get("name")), keyword);

            Predicate categoryName = cb.like(cb.lower(category.get("name")), keyword);
            wordPredicates.add(cb.or(name, description, brandName, categoryName));
        }

        return cb.and(wordPredicates.toArray(new Predicate[0]));
    }

    public static Specification<Product> hastcategory(){
        return (root, query, criteriaBuilder) ->{
            if (query.getResultType() != Logger.class){
                root.fetch("category",JoinType.INNER);
            }
            return criteriaBuilder.isNotNull(root.get("category"));
        };
    }

}