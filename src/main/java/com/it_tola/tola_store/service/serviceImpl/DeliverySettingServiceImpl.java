package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.DeliverySettingMapper;
import com.it_tola.tola_store.Repository.DeliverySettingRepository;
import com.it_tola.tola_store.common.entity.DeliverySetting;
import com.it_tola.tola_store.dto.DeliverySettingDto;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import com.it_tola.tola_store.service.DeliverySettingService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeliverySettingServiceImpl implements DeliverySettingService {
    private final DeliverySettingRepository deliverySettingRepository;
    private final DeliverySettingMapper deliverySettingMapper;
    @Override
    public DeliverySetting createDeliverySetting(DeliverySetting deliverySetting) {
        return deliverySettingRepository.save(deliverySetting) ;
    }

    @Override
    @Transactional
    public List<DeliverySetting> getDeliverySettings() {
        return deliverySettingRepository.findAll();
    }

    @Override
    @Transactional
    public List<DeliverySettingDto> getDeliverySettingsByIsActiveTrue() {
        return deliverySettingRepository
                .findByIsActiveTrue()
                .stream()
                .map(deliverySettingMapper::toResponse)
                .toList();
    }

    @Override
    public DeliverySetting updateStatusDeliverySetting(UUID id) {
        DeliverySetting deliverySetting = deliverySettingRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("deliverySetting"));
        deliverySetting.setIsActive(!deliverySetting.getIsActive());
        return deliverySettingRepository.save(deliverySetting);
    }
}
