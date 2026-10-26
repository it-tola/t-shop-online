package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddToCardDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderCartItemDto;
import com.tola.rupp.kh.store.SkinCareStore.service.AddToCartService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/addToCart")
@RequiredArgsConstructor
public class AddToCartController {
    private final AddToCartService addToCartService;

    @PostMapping
    public ResponseEntity<SingleResponse<List<OrderCartItemDto>>> addToCart(@RequestBody AddToCardDto dto) {
        addToCartService.addToCart(dto);
        List<OrderCartItemDto> items = addToCartService.getCartItems(dto.getUserId());
        return ResponseEntity
                .ok(SingleResponse.success("Added to cart successfully", items));
    }
    @GetMapping("/{userId}")
    public ResponseEntity<SingleResponse<List<OrderCartItemDto>>> getData(@PathVariable UUID userId) {
        return ResponseEntity
                .ok(SingleResponse.success("get successfully", addToCartService.getCartItems(userId)));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<OrderCartItemDto>>> getAll() {
        return ResponseEntity
                .ok(SingleResponse.success("retrieved data successfully ",addToCartService.getOrderCartItemDetails()));
    }   

    @GetMapping("/user/{userId}")
    public ResponseEntity<SingleResponse<List<OrderCartItemDto>>> getByUser(@PathVariable UUID userId) {
        return ResponseEntity
                .ok(SingleResponse.success("data is retrieved by user ",addToCartService.getOrderCartItemDetailsByUser(userId)));
    }
}
