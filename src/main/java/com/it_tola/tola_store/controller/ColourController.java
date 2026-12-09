package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Mapper.ColourMapper;
import com.it_tola.tola_store.common.entity.Colour;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.ColourDto;
import com.it_tola.tola_store.service.ColourService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/colour")
@RequiredArgsConstructor
public class ColourController {
    private final ColourService colourService;

    @PostMapping
    public ResponseEntity<SingleResponse<ColourDto>> create(@RequestBody @Valid ColourDto colourDto){

        Colour entity = ColourMapper.INSTANCE.toEntity(colourDto);
        Colour colour = colourService.create(entity);
        ColourDto dto = ColourMapper.INSTANCE.toDto(colour);

        return ResponseEntity
                .ok(SingleResponse
                .success("Color is created successfully", dto));
    }

    @GetMapping("{id}")
    public ResponseEntity<SingleResponse<ColourDto>> findById(@PathVariable UUID id){
        Colour byId = colourService.findById(id);
        ColourDto dto = ColourMapper.INSTANCE.toDto(byId);
        return ResponseEntity.ok(SingleResponse.success("FindById successfully", dto));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<ColourDto>>> findAll(){
        List<ColourDto> all = colourService.getAll();

        return ResponseEntity
                .ok(SingleResponse
                        .success("findAll successfully", all));
    }

    @PutMapping("{id}")
    public ResponseEntity<SingleResponse<ColourDto>> update(@PathVariable UUID id, @RequestBody ColourDto colourDto){
        Colour entity = ColourMapper.INSTANCE.toEntity(colourDto);
        Colour colour = colourService.update(id, entity);
        ColourDto dto = ColourMapper.INSTANCE.toDto(colour);
        return ResponseEntity
                .ok(SingleResponse.success("Color is updated successfully", dto));
    }

    @PatchMapping("{id}")
    public ResponseEntity<SingleResponse<ColourDto>> deleted(@PathVariable UUID id){
        colourService.delete(id);
        return  ResponseEntity
                .ok(SingleResponse.success("Color is deleted successfully", null));
    }
}
