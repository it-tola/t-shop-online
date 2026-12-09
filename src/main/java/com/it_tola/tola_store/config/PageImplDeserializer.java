package com.it_tola.tola_store.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import org.springframework.data.domain.PageImpl;

import java.io.IOException;

@SuppressWarnings("rawtypes")
public class PageImplDeserializer extends JsonDeserializer<PageImpl> {

    private final PageDeserializer delegate = new PageDeserializer();

    @Override
    public PageImpl deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        return (PageImpl) delegate.deserialize(p, ctxt);
    }
}
