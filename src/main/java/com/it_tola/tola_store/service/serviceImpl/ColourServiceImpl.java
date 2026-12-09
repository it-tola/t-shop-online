package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.ColourMapper;
import com.it_tola.tola_store.Repository.ColourRepository;
import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.entity.Colour;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.dto.ColourDto;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import com.it_tola.tola_store.service.ColourService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ColourServiceImpl implements ColourService {
    private final ColourRepository colourRepository;
    private final ColourMapper colourMapper;

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "COLOUR", description = "Created Colour")
    public Colour create(Colour colour) {
        colour.setIsActive(true);
        return colourRepository.save(colour);
    }

    @Override
    public Colour findById(UUID id) {
        return colourRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Colour not found" + id));
    }

    @Override
    public List<ColourDto> getAll() {
        List<Colour> all = colourRepository.findByIsActiveTrue();
        return all.stream()
                .map(colourMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "COLOUR", description = "Updated Colour")
    public Colour update(UUID id, Colour colour) {
        Colour byId = findById(id);
        byId.setName(colour.getName());
        return colourRepository.save(byId);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.DELETE, module = "COLOUR", description = "Deleted/Toggled Colour")
    public void delete(UUID id) {
        Colour colour = colourRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Colour not found" + id));
        colour.setIsActive(!colour.getIsActive());
        colourRepository.save(colour);
    }
}
