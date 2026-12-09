package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.BarCodeDto;

import java.util.List;
import java.util.UUID;

public interface BarCodeService {

    List<BarCodeDto> create(UUID productId, List<String> barcodes);

    /** Scan a barcode and return the matching product details. */
    BarCodeDto findByBarcode(String barcode);

    /**
     * Mark {@code quantity} unsold barcodes for the given product as sold.
     * Called automatically when a payment is confirmed.
     */
    void markBarcodesSold(UUID productId, int quantity);
}