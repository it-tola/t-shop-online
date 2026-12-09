package com.it_tola.tola_store.Mapper;

import com.it_tola.tola_store.common.entity.SupportConversation;
import com.it_tola.tola_store.dto.response.ChatResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SupportConversationMapper {

    @Mapping(target = "requesterId", source = "requester.id")
    @Mapping(target = "requesterName", expression =
            "java(conversation.getRequester().getFirstName() + \" \" + conversation.getRequester().getLastName())")
    @Mapping(target = "assignedAdminId", source = "assignedAdmin.id")
    @Mapping(target = "assignedAdminName", expression =
            "java(conversation.getAssignedAdmin() != null ? conversation.getAssignedAdmin().getFirstName() + \" \" + conversation.getAssignedAdmin().getLastName() : null)")
    ChatResponse.SupportConversationResponse toResponse(SupportConversation conversation);
}