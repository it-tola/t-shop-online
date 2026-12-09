package com.it_tola.tola_store.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("rawtypes")
public class PageDeserializer extends JsonDeserializer<Page> {

    @Override
    public Page deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        ObjectMapper mapper = (ObjectMapper) p.getCodec();
        JsonNode node = mapper.readTree(p);

        if (node == null || node.isNull()) {
            return Page.empty();
        }

        List<Object> content = new ArrayList<>();
        JsonNode contentNode = node.get("content");
        if (contentNode != null && !contentNode.isNull()) {
            Object val = mapper.treeToValue(contentNode, Object.class);
            if (val instanceof List<?> list) {
                content.addAll(list);
            } else if (val != null) {
                content.add(val);
            }
        }

        long totalElements = content.size();
        if (node.hasNonNull("totalElements")) {
            totalElements = node.get("totalElements").asLong();
        } else if (node.hasNonNull("total")) {
            totalElements = node.get("total").asLong();
        }

        int number = 0;
        if (node.hasNonNull("number")) {
            number = node.get("number").asInt();
        } else if (node.hasNonNull("page")) {
            number = node.get("page").asInt();
        } else if (node.hasNonNull("pageable") && node.get("pageable").hasNonNull("pageNumber")) {
            number = node.get("pageable").get("pageNumber").asInt();
        }

        int size = 10;
        if (node.hasNonNull("size")) {
            size = node.get("size").asInt();
        } else if (node.hasNonNull("pageable") && node.get("pageable").hasNonNull("pageSize")) {
            size = node.get("pageable").get("pageSize").asInt();
        }
        if (size <= 0) {
            size = content.isEmpty() ? 10 : content.size();
        }

        Pageable pageable = PageRequest.of(Math.max(0, number), Math.max(1, size));
        return new PageImpl<>(content, pageable, totalElements);
    }
}
