package com.it_tola.tola_store.Mapper;


import com.it_tola.tola_store.common.entity.AuditLog;
import com.it_tola.tola_store.dto.response.AuditLogResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;


@Mapper(componentModel = "spring")
public interface AuditLogMapper {

    AuditLogMapper INSTANCE = Mappers.getMapper(AuditLogMapper.class);

    AuditLogResponseDto toDto(AuditLog entity);

//    List<AuditLogResponseDto> toDtoList(List<AuditLog> entities);
}