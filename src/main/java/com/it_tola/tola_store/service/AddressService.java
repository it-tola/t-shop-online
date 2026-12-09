package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Addresses;
import com.it_tola.tola_store.dto.AddressDto;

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
