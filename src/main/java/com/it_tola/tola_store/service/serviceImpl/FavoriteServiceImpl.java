package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.FavoriteRepository;
import com.it_tola.tola_store.Repository.ProductRepository;
import com.it_tola.tola_store.Repository.UserRepository;
import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.entity.Favorite;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.User;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.dto.FavoriteDto;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import com.it_tola.tola_store.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    @CacheEvict(value = "favourite", allEntries = true)
    @Auditable(actions = AuditActions.CREATE, module = "FAVORITE", description = "Added Favorite Product")
    public Favorite create(Favorite favorite) {
        User user = userRepository.findById(favorite.getUser().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with: " + favorite.getUser().getId()));

        Product product = productRepository.findById(favorite.getProduct().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with: " + favorite.getProduct().getId()));

        favorite.setUser(user);
        favorite.setProduct(product);
        favorite.setIsActive(true);
        return favoriteRepository.save(favorite);
    }

    @Override
    @Cacheable(
            value = "favourite",
            key = "'page:' + #pageable.pageNumber + ':size:' + #pageable.pageSize + ':sort:' + #pageable.sort")
    @Transactional(readOnly = true)
    public PageImpl<FavoriteDto> getAll(Pageable pageable) {
        Page<Favorite> favoritePage = favoriteRepository.findByIsActiveTrue(pageable);
        List<FavoriteDto> content = favoritePage
                .map(p -> FavoriteDto
                        .builder()
                        .id(p.getId())
                        .productId(p.getProduct().getId())
                        .productName(p.getProduct().getName())
                        .productDescription(p.getProduct().getDescription())
                        .discountPrice(p.getProduct().getDiscountPrice())
                        .availableStock(p.getProduct().getAvailableStock())
                        .salePrice(p.getProduct().getSalePrice())
                        .thumbnail(p.getProduct().getThumbnail())
                        .userId(p.getUser().getId())
                        .build()
                )
                .getContent();
        return new PageImpl<>(content, pageable, favoritePage.getTotalElements());
    }

    @Override
    @Transactional
    @CacheEvict(value = "favourite", allEntries = true)
    @Auditable(actions = AuditActions.DELETE, module = "FAVORITE", description = "Deleted/Toggled Favorite Product")
    public void deleted(UUID id) {
        Favorite favorite = favoriteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite not found" + id));

        favorite.setIsActive(!favorite.getIsActive());
        favoriteRepository.save(favorite);
    }
}
