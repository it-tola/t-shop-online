package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.Favorite;
import com.it_tola.tola_store.dto.FavoriteDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface FavoriteMapper {

    FavoriteMapper mapperInstance = Mappers.getMapper(FavoriteMapper.class);

    @Mapping(target = "product.id",source = "productId")
    @Mapping(target = "user.id",source = "userId")
    Favorite toEntity(FavoriteDto favoriteDto);

    @Mapping(target = "id",source = "id")
    @Mapping(target = "productId",source = "product.id")
    @Mapping(target = "productName",source = "product.name")
    @Mapping(target = "userId",source = "user.id")
    @Mapping(target = "availableStock",source = "product.availableStock")
    @Mapping(target = "salePrice",source = "product.salePrice")
    @Mapping(target = "discountPrice",source = "product.discountPrice")
    @Mapping(target = "productDescription",source = "product.description")
    @Mapping(target = "thumbnail",source = "product.thumbnail")
    FavoriteDto toDto(Favorite favorite);
}
