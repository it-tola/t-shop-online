package com.tola.rupp.kh.store.SkinCareStore.Repository;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.ProductBarcode;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.BarcodeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BarCodeRepository extends JpaRepository<ProductBarcode, UUID> {
    List<ProductBarcode> findAllByBarcodeIn(List<String> barcodes);

    Optional<ProductBarcode> findByBarcode(String barcode);

    // All unsold barcodes for a given product — used to mark as sold on payment
    List<ProductBarcode> findByProduct_IdAndStatus(UUID productId, BarcodeStatus status);
}
