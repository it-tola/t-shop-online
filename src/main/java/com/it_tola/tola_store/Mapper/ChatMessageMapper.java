package com.it_tola.tola_store.Mapper;


import com.it_tola.tola_store.common.entity.ChatMessage;
import com.it_tola.tola_store.common.entity.ChatSession;
import com.it_tola.tola_store.dto.ChatDto;
import com.it_tola.tola_store.dto.ChatSessionDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ChatMessageMapper {

    ChatDto toDto(ChatMessage entity);

    List<ChatDto> toDtoList(List<ChatMessage> entities);

    @Mapping(target = "userId", source = "user.id")
    ChatSessionDto toSessionDto(ChatSession entity);
}