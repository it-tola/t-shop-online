package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.ProductRepository;
import com.it_tola.tola_store.common.entity.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ProductContextService {

    private static final int MAX_PRODUCTS_IN_CONTEXT = 5;
    private static final int MAX_KEYWORDS = 5; // cap how many DB round trips we make per query

    private static final Set<String> STOPWORDS = Set.of(
            "the", "a", "an", "is", "are", "for", "and", "or", "of", "to",
            "what", "which", "how", "do", "you", "have", "i", "me", "my"
    );

    private final ProductRepository productRepository;

    public String buildContext(String userQuery) {
        List<String> keywords = extractKeywords(userQuery);
        Set<Product> matches = new LinkedHashSet<>();

        for (String keyword : keywords) {
            Page<Product> page = productRepository.searchByKeyword(
                    keyword, PageRequest.of(0, MAX_PRODUCTS_IN_CONTEXT));
            matches.addAll(page.getContent());

            if (matches.size() >= MAX_PRODUCTS_IN_CONTEXT) {
                break;
            }
        }

        if (matches.isEmpty()) {
            return "Product catalog: (no matching products found for this query)";
        }

        StringBuilder sb = new StringBuilder("Product catalog:\n");
        matches.stream().limit(MAX_PRODUCTS_IN_CONTEXT).forEach(p -> {
            String category = p.getCategory() != null ? p.getCategory().getName() : "Unknown";
            String brand = p.getBrand() != null ? p.getBrand().getName() : "Unknown";
            sb.append("""
                    Product: %s
                    Price: $%s
                    Category: %s
                    Brand: %s
                    Description: %s
                    """.formatted(p.getName(),
                    p.getSalePrice(),
                    category,
                    brand,
                    p.getDescription()));
        });

        return sb.toString();
    }

    private List<String> extractKeywords(String userQuery) {
        return Stream.of(userQuery.toLowerCase().split("\\W+"))
                .filter(w -> w.length() > 2 && !STOPWORDS.contains(w))
                .distinct()
                .limit(MAX_KEYWORDS)
                .collect(Collectors.toList());
    }
}