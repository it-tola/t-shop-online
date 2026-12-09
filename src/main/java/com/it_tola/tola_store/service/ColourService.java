package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Colour;
import com.it_tola.tola_store.dto.ColourDto;

import java.util.List;
import java.util.UUID;

public interface ColourService {

    Colour create(Colour colour);

    Colour findById(UUID id);

    List<ColourDto> getAll();

    Colour update(UUID id, Colour colour);

    void delete(UUID id);
}
