package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Mapper.FavoriteMapper;
import com.it_tola.tola_store.common.entity.Favorite;
import com.it_tola.tola_store.data.MultipleResponse;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.FavoriteDto;
import com.it_tola.tola_store.service.FavoriteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping
    public ResponseEntity<SingleResponse<FavoriteDto>> create(@RequestBody @Valid FavoriteDto favoriteDto){
        Favorite entity = FavoriteMapper.mapperInstance.toEntity(favoriteDto);
        entity = favoriteService.create(entity);
        return ResponseEntity
                .ok(SingleResponse
                        .success("Add Favourite successfully",FavoriteMapper.mapperInstance.toDto(entity)));
    }

    @GetMapping
    public ResponseEntity<MultipleResponse<FavoriteDto>> retrievedFavouriteProducts(@RequestParam(defaultValue = "0") int page,
                                                                                          @RequestParam(defaultValue = "10") int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        PageImpl<FavoriteDto> dtoPage = favoriteService.getAll(pageable);
        return ResponseEntity.ok(MultipleResponse.success("Product Favourite Successfully ..!",dtoPage));
    }

    @PatchMapping("{id}")
    public ResponseEntity<SingleResponse<?>> deleteById(@PathVariable UUID id){
        favoriteService.deleted(id);
        return ResponseEntity.ok(SingleResponse.success("UnFavourite Successfully",null));
    }
}
