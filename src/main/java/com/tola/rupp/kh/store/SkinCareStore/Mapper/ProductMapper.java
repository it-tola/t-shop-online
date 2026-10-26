package com.tola.rupp.kh.store.SkinCareStore.Mapper;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Colour;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Product;
import com.tola.rupp.kh.store.SkinCareStore.dto.ColourDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ProductDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.UploadProductImageDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.ProductUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    ProductMapper INSTANCE = Mappers.getMapper(ProductMapper.class);

    @Mapping(target = "name",source = "name")
    @Mapping(target = "description",source = "description")
    @Mapping(target = "availableStock",source = "availableStock")
    @Mapping(target = "salePrice",source = "salePrice")
    @Mapping(target = "discountPrice",source = "discountPrice")
    @Mapping(target = "thumbnail",source = "thumbnail")
    @Mapping(target = "brand.id",source = "brandId")
    @Mapping(target = "colours", source = "colourIds")
    @Mapping(target = "category.id",source = "categoryId")
    Product toRequest(ProductDto productDto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "availableStock", ignore = true)
    @Mapping(target = "productBarcodes", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "salePrice", source = "salePrice")
    @Mapping(target = "discountPrice", source = "discountPrice")
    @Mapping(target = "thumbnail", source = "thumbnail")
    @Mapping(target = "brand.id", source = "brandId")
    @Mapping(target = "colours", source = "colourIds")
    @Mapping(target = "category.id", source = "categoryId")
    Product toRequest(ProductUpdateRequest request);

    @Mapping(target = "id",source = "id")
    @Mapping(target = "name",source = "name")
    @Mapping(target = "availableStock",source = "availableStock")
    @Mapping(target = "description",source = "description")
    @Mapping(target = "thumbnail",source = "thumbnail")
    @Mapping(target = "salePrice",source = "salePrice")
    @Mapping(target = "discountPrice",source = "discountPrice")
    @Mapping(target = "isActive",source = "isActive")
    @Mapping(target = "createdDate",source = "createdAt")
    @Mapping(target = "updatedAt",source = "updatedAt")
    @Mapping(target = "brandId",source = "brand.id")
    @Mapping(target = "brandName",source = "brand.name")
    @Mapping(target = "categoryId",source = "category.id")
    @Mapping(target = "categoryName",source = "category.name")
    @Mapping(target = "colourIds", ignore = true)
    @Mapping(target = "productImages",expression = "java(mapProductImages(product))")
    @Mapping(target = "colourDto",expression = "java(mapColour(product))")
    ProductDto toResponse(Product product);

    default Colour mapColour(UUID colourId) {
        if (colourId == null) {
            return null;
        }
        Colour colour = new Colour();
        colour.setId(colourId);
        return colour;
    }

    default List<UploadProductImageDto> mapProductImages(Product product) {
        if (product == null || product.getImages() == null) {
            return new ArrayList<>();
        }
        return product.getImages().stream()
                .map(img -> UploadProductImageDto.builder()
                        .id(img.getId())
                        .productId(img.getProduct() != null ? img.getProduct().getId() : (product != null ? product.getId() : null))
                        .url(img.getImageUrl())
                        .isActive(img.getIsActive())
                        .createdAt(img.getCreatedAt())
                        .updatedAt(img.getUpdatedAt())
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    default List<ColourDto> mapColour(Product product) {
        if (product == null || product.getColours() == null) {
            return new ArrayList<>();
        }
        return product.getColours().stream()
                .map(img -> ColourDto.builder()
                        .id(img.getId())
                        .updatedAt(img.getUpdatedAt())
                        .isActive(img.getIsActive())
                        .createdAt(img.getCreatedAt())
                        .name(img.getName())
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
