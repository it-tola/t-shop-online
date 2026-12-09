package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.DeliverySetting;
import com.it_tola.tola_store.dto.DeliverySettingDto;

import java.util.List;
import java.util.UUID;

public interface DeliverySettingService {

    DeliverySetting createDeliverySetting(DeliverySetting deliverySetting);

    List<DeliverySetting> getDeliverySettings();

    List<DeliverySettingDto> getDeliverySettingsByIsActiveTrue();

    DeliverySetting updateStatusDeliverySetting(UUID id);
}
