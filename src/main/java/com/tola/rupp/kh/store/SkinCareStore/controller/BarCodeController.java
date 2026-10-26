package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.BarCodeDto;
import com.tola.rupp.kh.store.SkinCareStore.service.BarCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/barCodeScan")
@RequiredArgsConstructor
public class BarCodeController {

    private final BarCodeService barCodeService;

    /** Create one or more barcodes for a product. */
    @PostMapping
    public ResponseEntity<SingleResponse<List<BarCodeDto>>> create(
            @RequestBody BarCodeDto request) {

        List<BarCodeDto> saved = barCodeService.create(
                request.getProductId(),
                request.getBarcode()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(SingleResponse.success("Barcodes created successfully", saved));
    }

    /**
     * Scan a barcode and retrieve the associated product.
     *
     * <p>Example: {@code GET /api/v1/barCodeScan/find/123456789012}</p>
     */
    @GetMapping("/find/{barcode}")
    public ResponseEntity<SingleResponse<BarCodeDto>> findByBarcode(
            @PathVariable String barcode) {

        BarCodeDto result = barCodeService.findByBarcode(barcode);
        return ResponseEntity.ok(
                SingleResponse.success("Product found for barcode: " + barcode, result));
    }
}
