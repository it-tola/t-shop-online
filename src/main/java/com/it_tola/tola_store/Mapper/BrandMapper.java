package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.Brand;
import com.it_tola.tola_store.dto.BrandDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface BrandMapper {

    BrandMapper INSTANCE = Mappers.getMapper(BrandMapper.class);

    @Mapping(target = "name", source = "name")
    @Mapping(target = "slug",source = "slug")
    @Mapping(target = "description",source = "description")
    Brand toRequest(BrandDto brandDto);

    @Mapping(target = "id",source = "id")
    @Mapping(target = "name",source = "name")
    @Mapping(target = "slug",source = "slug")
    @Mapping(target = "isActive",source = "isActive")
    @Mapping(target = "description",source = "description")
    @Mapping(target = "createdAt",source = "createdAt")
    @Mapping(target = "updatedAt",source = "updatedAt")
    BrandDto toResponse(Brand brand);

}
