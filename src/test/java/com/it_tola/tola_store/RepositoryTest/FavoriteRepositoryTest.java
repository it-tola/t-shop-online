package com.it_tola.tola_store.RepositoryTest;


import com.it_tola.tola_store.Repository.FavoriteRepository;
import com.it_tola.tola_store.common.entity.Favorite;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice test for FavoriteRepository using @DataJpaTest.
 * This boots only the JPA layer (repositories + an embedded/test datasource),
 * not the full application context, and each test runs in its own
 * transaction that is rolled back afterward.
 * <p>
 * NOTE: Favorite/Product/User field names below are assumed
 * (id, isActive, product, user with no-arg constructors + setters).
 * Adjust setUp() to match your actual entity definitions if they differ.
 * <p>
 * Requires a test-scoped datasource (e.g. H2) configured for the "test"
 * profile, or your @DataJpaTest will fall back to whatever embedded DB
 * is on the classpath.
 */
@DataJpaTest
@ActiveProfiles("test")
class FavoriteRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private FavoriteRepository favoriteRepository;

    private Product product;
    private User user;

    @BeforeEach
    void setUp() {
        product = new Product();
        // TODO: set required non-null fields on Product (name, price, etc.)
        entityManager.persist(product);

        user = new User();
        // TODO: set required non-null fields on User (email, password, etc.)
        entityManager.persist(user);
    }

    private Favorite newFavorite(boolean active) {
        Favorite favorite = new Favorite();
        favorite.setProduct(product);
        favorite.setUser(user);
        favorite.setIsActive(active);
        return favorite;
    }

    @Test
    void findByIsActiveTrue_returnsOnlyActiveFavorites() {
        entityManager.persistAndFlush(newFavorite(true));
        entityManager.persistAndFlush(newFavorite(false));
        entityManager.persistAndFlush(newFavorite(true));

        Pageable pageable = PageRequest.of(0, 10);
        Page<Favorite> page = favoriteRepository.findByIsActiveTrue(pageable);

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent())
                .allSatisfy(favorite -> assertThat(favorite.getIsActive()).isTrue());
    }

    @Test
    void findByIsActiveTrue_respectsPagination() {
        for (int i = 0; i < 5; i++) {
            entityManager.persistAndFlush(newFavorite(true));
        }

        Page<Favorite> firstPage = favoriteRepository.findByIsActiveTrue(PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(5);
        assertThat(firstPage.getTotalPages()).isEqualTo(3);
    }

    @Test
    void findByIsActiveTrue_returnsEmptyPage_whenNoActiveFavorites() {
        entityManager.persistAndFlush(newFavorite(false));

        Page<Favorite> page = favoriteRepository.findByIsActiveTrue(PageRequest.of(0, 10));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void countByIsActiveTrue_countsOnlyActiveFavorites() {
        entityManager.persistAndFlush(newFavorite(true));
        entityManager.persistAndFlush(newFavorite(true));
        entityManager.persistAndFlush(newFavorite(false));

        long count = favoriteRepository.countByIsActiveTrue();

        assertThat(count).isEqualTo(2);
    }

    @Test
    void countByIsActiveTrue_returnsZero_whenNoFavoritesExist() {
        long count = favoriteRepository.countByIsActiveTrue();

        assertThat(count).isZero();
    }
}