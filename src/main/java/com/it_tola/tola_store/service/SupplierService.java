package com.it_tola.tola_store.service;

import com.it_tola.tola_store.common.entity.Supplier;
import com.it_tola.tola_store.dto.SupplierDto;

import java.util.List;

public interface SupplierService {

    Supplier create(Supplier supplier);

    List<SupplierDto> getAll();
}
