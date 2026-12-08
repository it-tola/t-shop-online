package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring", builder = @Builder(disableBuilder = true))
public interface AddressMapper {

    AddressMapper INSTANCE = Mappers.getMapper(AddressMapper.class);

    @Mapping(target = "user", ignore = true)
    Addresses toEntity(AddressDto addressDto);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "uppdatedAt", ignore = true)
    AddressDto toresponse(Addresses addresses);

    default AddressDto toResponse(Addresses addresses) {
        return toresponse(addresses);
    }
}
