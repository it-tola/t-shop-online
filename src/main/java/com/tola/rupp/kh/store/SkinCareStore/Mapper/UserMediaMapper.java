package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.UserMedia;
import com.tola.rupp.kh.store.SkinCareStore.dto.UserMediaDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;


@Mapper(componentModel = "spring")
public interface UserMediaMapper {

    UserMediaMapper INSTANCE = Mappers.getMapper(UserMediaMapper.class);

    @Mapping(target = "url", source = "url")
    @Mapping(target = "mediaType", source = "mediaType")
    @Mapping(source = "userId", target = "user.id")
    UserMedia toEntity(UserMediaDto userMediaDto);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "url", source = "url")
    @Mapping(target = "isActive", source = "isActive")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "mediaType", source = "mediaType")
    @Mapping(source = "user.id", target = "userId")
    UserMediaDto toResponse(UserMedia userMedia);

}