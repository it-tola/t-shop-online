package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Mapper.DeliverySettingMapper;
import com.it_tola.tola_store.common.entity.DeliverySetting;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.DeliverySettingDto;
import com.it_tola.tola_store.service.DeliverySettingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequestMapping("delivery")
@RestController
@RequiredArgsConstructor
public class DeliverySettingController {
    private final DeliverySettingService deliverySettingService;
    private final DeliverySettingMapper deliverySettingMapper;


    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SingleResponse<DeliverySettingDto>> create(@RequestBody @Valid DeliverySettingDto deliverySettingDto) {
        DeliverySetting entity = deliverySettingMapper.toEntity(deliverySettingDto);
        DeliverySetting deliverySetting = deliverySettingService.createDeliverySetting(entity);
        DeliverySettingDto response = deliverySettingMapper.toResponse(deliverySetting);

        return ResponseEntity.status(HttpStatus.CREATED).body(SingleResponse.success("create delivery method successfully",response));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<DeliverySettingDto>>> getAll() {
        List<DeliverySetting> deliverySettings = deliverySettingService.getDeliverySettings();
        List<DeliverySettingDto> settingDtoList = deliverySettings
                .stream()
                .map(deliverySettingMapper::toResponse)
                .toList();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(SingleResponse.success("get delivery method successfully",settingDtoList));
    }
    @GetMapping("/user/Views")
    public ResponseEntity<SingleResponse<List<DeliverySettingDto>>> getUserViews() {
        List<DeliverySettingDto> settingDtoList = deliverySettingService
                .getDeliverySettingsByIsActiveTrue();
        return ResponseEntity
                .ok(SingleResponse
                        .success("retrieved data successfully", settingDtoList));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SingleResponse<DeliverySettingDto>> updateStatus(@PathVariable UUID id) {
        DeliverySetting deliverySetting = deliverySettingService
                .updateStatusDeliverySetting(id);
        DeliverySettingDto response = deliverySettingMapper
                .toResponse(deliverySetting);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(SingleResponse
                        .success("update delivery method successfully",response));
    }

}
