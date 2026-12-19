package com.it_tola.tola_store.service.serviceImpl;

import com.it_tola.tola_store.Mapper.BarCodeMapper;
import com.it_tola.tola_store.Repository.BarCodeRepository;
import com.it_tola.tola_store.Repository.OrderItemDetailRepository;
import com.it_tola.tola_store.Repository.ProductRepository;
import com.it_tola.tola_store.common.entity.ProductBarcode;
import com.it_tola.tola_store.common.entity.OrderItemDetail;
import com.it_tola.tola_store.common.entity.Product;
import com.it_tola.tola_store.common.enums.BarcodeStatus;
import com.it_tola.tola_store.dto.BarCodeDto;
import com.it_tola.tola_store.exception.DuplicateResourceException;
import com.it_tola.tola_store.exception.ResourceNotFoundException;
import com.it_tola.tola_store.service.BarCodeService;
import com.it_tola.tola_store.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BarCodeServiceImpl implements BarCodeService {

    private final BarCodeRepository barCodeRepository;
    private final BarCodeMapper barCodeMapper;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final ProductService productService;
    private final ProductRepository productRepository;

    // Create

    @Override
    @Transactional
    public List<BarCodeDto> create(UUID productId, List<String> barcodes) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));

        List<String> existing = barCodeRepository.findAllByBarcodeIn(barcodes)
                .stream()
                .map(ProductBarcode::getBarcode)
                .toList();

        List<String> newBarcodes = barcodes.stream()
                .filter(b -> !existing.contains(b))
                .toList();

        if (newBarcodes.isEmpty()) {
            throw new DuplicateResourceException(
                    "All barcodes already exist: " + existing);
        }

        List<ProductBarcode> entities = newBarcodes.stream()
                .map(barcode -> {
                    ProductBarcode entity = new ProductBarcode();
                    entity.setBarcode(barcode);
                    entity.setProduct(product);
                    entity.setStatus(BarcodeStatus.unsold);
                    entity.setIsActive(true);
                    return entity;
                })
                .toList();

        List<ProductBarcode> saved = barCodeRepository.saveAll(entities);
        return barCodeMapper.toDtoList(saved);
    }

    // ─── Find by barcode (scan)

    @Override
    @Transactional(readOnly = true)
    public BarCodeDto findByBarcode(String barcode) {
        ProductBarcode pb = barCodeRepository.findByBarcode(barcode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No product found for barcode: " + barcode));
        return barCodeMapper.toDto(pb);
    }

    // Mark sold on payment success

    @Override
    @Transactional
    public void markBarcodesSold(UUID productId, int quantity) {
        List<ProductBarcode> unsold = barCodeRepository
                .findByProduct_IdAndStatus(productId, BarcodeStatus.unsold);

        if (unsold.isEmpty()) {
            log.warn("No unsold barcodes found for product {}, skipping status update", productId);
            return;
        }

        // Mark only as many barcodes as were ordered (quantity)
        int toMark = Math.min(quantity, unsold.size());
        List<ProductBarcode> toUpdate = unsold.subList(0, toMark);

        toUpdate.forEach(pb -> {
            pb.setStatus(BarcodeStatus.sold);
            pb.setUpdatedAt(LocalDate.now());
            pb.setSoldDate(LocalDateTime.now());
        });

        barCodeRepository.saveAll(toUpdate);
        log.info("Marked {} barcode(s) as sold for product {}", toMark, productId);
    }

    @Override
    @Transactional
    public void fulfillOrder(UUID orderId) {
        List<OrderItemDetail> items = orderItemDetailRepository.findByIdOrderId(orderId);
        for (OrderItemDetail item : items) {
            Product product = item.getProduct();
            int quantity = item.getQuantity();
            markBarcodesSold(product.getId(), quantity);
            productService.reduceStock(product.getId(), quantity);
        }
    }

    @Override
    @Transactional
    public void reduceStock(UUID productId, int quantity) {
        productService.reduceStock(productId, quantity);
    }
}
