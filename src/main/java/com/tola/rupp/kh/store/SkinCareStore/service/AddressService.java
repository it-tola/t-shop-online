package com.tola.rupp.kh.store.SkinCareStore.service;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;

import java.util.List;
import java.util.UUID;

public interface AddressService {

    Addresses created(AddressDto addressDto);

    Addresses updated(AddressDto addressDto);

    Addresses updated(UUID id, AddressDto addressDto);

    Addresses getById(UUID id);

    void delete(UUID id);

    Addresses setDefault(UUID id);

    List<Addresses> addressList();

    List<Addresses> addressListByUser(UUID userId);
}
