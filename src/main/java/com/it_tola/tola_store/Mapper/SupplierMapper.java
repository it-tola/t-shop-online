package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.Supplier;
import com.it_tola.tola_store.dto.SupplierDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface SupplierMapper {
    SupplierMapper INSTANCE = Mappers.getMapper(SupplierMapper.class);

    @Mapping(target = "supplierName",source = "supplierName")
    @Mapping(target = "supplierGender",source = "supplierGender")
    @Mapping(target = "supplierPhoneNumber",source = "supplierPhoneNumber")
    Supplier toRequest(SupplierDto supplierDto);

    @Mapping(target = "id",source = "id")
    @Mapping(target = "supplierPhoneNumber",source = "supplierPhoneNumber")
    @Mapping(target = "supplierGender",source = "supplierGender")
    @Mapping(target = "supplierName",source = "supplierName")
    @Mapping(target = "createdAt",source = "createdAt")
    @Mapping(target = "isActive",source = "isActive")
    @Mapping(target = "updatedAt",source = "updatedAt")
    SupplierDto toResponse(Supplier supplier);
}
