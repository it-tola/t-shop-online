package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.OrderMapper;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.EncryptResponse;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Order;
import com.tola.rupp.kh.store.SkinCareStore.data.SingleResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ReportOrderDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.OrderDetailResponse;
import com.tola.rupp.kh.store.SkinCareStore.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<SingleResponse<OrderDto>> orderProduct(@RequestBody OrderDto orderDto) {
        OrderDto savedOrder = orderService.orderProduct(orderDto);
        return ResponseEntity.ok(SingleResponse.success("Order Product Successfully", savedOrder));
    }

    @GetMapping
    public ResponseEntity<SingleResponse<List<OrderDto>>> getOrderProduct(){
        return ResponseEntity.ok(SingleResponse.success("Order Product Successfully",null));
    }
    @GetMapping("/report")
    @EncryptResponse
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<SingleResponse<List<ReportOrderDto>>> getOrderReport(){
        List<ReportOrderDto> reports = orderService.getOrderReport();

        return ResponseEntity.ok(
                SingleResponse.<List<ReportOrderDto>>builder()
                        .success(true)
                        .message("Order report retrieved successfully.")
                        .data(reports)
                        .build()
        );
    }

    @PutMapping("update-order-status/{id}")
    public ResponseEntity<SingleResponse<OrderDto>> updateOrderStatus(@PathVariable UUID id, @RequestBody @Valid OrderDto orderDto){
        Order entity = OrderMapper.INSTANCE.toEntity(orderDto);
        Order order = orderService.updateStatusOrder(id, entity);
        OrderDto dto = OrderMapper.INSTANCE.toDto(order);
        return ResponseEntity
                .ok(SingleResponse
                        .success("update status order completed!!",dto));
    }

    @GetMapping("/report/{userId}")
    public ResponseEntity<SingleResponse<List<ReportOrderDto>>> getOrderReport(@PathVariable UUID userId){
        List<ReportOrderDto> reports = orderService.findByUserOrderReport(userId);

        return ResponseEntity.ok(
                SingleResponse.<List<ReportOrderDto>>builder()
                        .success(true)
                        .message("Order report retrieved successfully.")
                        .data(reports)
                        .build()
        );
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<SingleResponse<OrderDetailResponse>> getOrderDetail(@PathVariable UUID orderId) {
        return ResponseEntity.ok(SingleResponse.success("Transcript generate successfully",orderService.getOrderDetail(orderId)));
    }
}
