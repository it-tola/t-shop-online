package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Repository.SupplierRepository;
import com.it_tola.tola_store.audit.annotation.Auditable;
import com.it_tola.tola_store.common.entity.Supplier;
import com.it_tola.tola_store.common.enums.AuditActions;
import com.it_tola.tola_store.dto.SupplierDto;
import com.it_tola.tola_store.service.SupplierService;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@ToString
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "SUPPLIER", description = "Created Supplier")
    public Supplier create(Supplier supplier) {
        supplier.setIsActive(true);
        supplier.setCreatedAt(LocalDate.now());
        supplier.setUpdatedAt(LocalDate.now());
        return supplierRepository.save(supplier);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierDto> getAll() {
        List<Supplier> all = supplierRepository.findByIsActiveTrue();
        return all.stream()
                .map(s -> SupplierDto.builder()
                        .id(s.getId())
                        .supplierName(s.getSupplierName())
                        .supplierGender(s.getSupplierGender())
                        .supplierPhoneNumber(s.getSupplierPhoneNumber())
                        .isActive(s.getIsActive())
                        .createdAt(s.getCreatedAt())
                        .updatedAt(s.getUpdatedAt())
                        .build()
                )
                .toList();
    }
}
