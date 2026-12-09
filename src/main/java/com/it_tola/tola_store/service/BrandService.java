package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Brand;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import lombok.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BrandService {
    Brand create(Brand brand);

    List<Brand> findAll(Boolean isActive);

    Optional<Brand> findById(@NonNull UUID id) throws ResourceNotFoundException;

    Brand update(UUID id, Brand brand);

    void delete(UUID id);
}
