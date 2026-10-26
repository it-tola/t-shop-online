package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.ProductBarcode;
import com.tola.rupp.kh.store.SkinCareStore.dto.BarCodeDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.Collections;
import java.util.List;

@Mapper(componentModel = "spring")
public interface BarCodeMapper {
    BarCodeMapper INSTANCE = Mappers.getMapper(BarCodeMapper.class);

    @Mapping(target = "id",          source = "id")
    @Mapping(target = "barcode",     source = "barcode", qualifiedByName = "wrapBarcode")
    @Mapping(target = "productId",   source = "product.id")
    @Mapping(target = "productName", source = "product.name")
    @Mapping(target = "isActive",    source = "isActive")
    @Mapping(target = "status",      source = "status")
    @Mapping(target = "createdAt",   source = "createdAt")
    @Mapping(target = "updatedAt",   source = "updatedAt")
    BarCodeDto toDto(ProductBarcode productBarcode);

    List<BarCodeDto> toDtoList(List<ProductBarcode> productBarcodes);

    @Named("wrapBarcode")
    default List<String> wrapBarcode(String barcode) {
        return barcode == null ? Collections.emptyList() : List.of(barcode);
    }
}