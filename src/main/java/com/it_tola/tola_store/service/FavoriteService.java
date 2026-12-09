package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Favorite;
import com.it_tola.tola_store.dto.FavoriteDto;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface FavoriteService {
    Favorite create(Favorite favorite);

    PageImpl<FavoriteDto> getAll(Pageable pageable);

    void deleted(UUID id);
}
