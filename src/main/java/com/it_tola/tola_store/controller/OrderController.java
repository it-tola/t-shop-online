package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.Mapper.OrderMapper;
import com.it_tola.tola_store.common.entity.Order;
import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.OrderDto;
import com.it_tola.tola_store.dto.ReportOrderDto;
import com.it_tola.tola_store.dto.response.OrderDetailResponse;
import com.it_tola.tola_store.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    public ResponseEntity<SingleResponse<List<ReportOrderDto>>> getOrderReport(){
        List<ReportOrderDto> reports = orderService.getOrderReport();
        return ResponseEntity.ok(SingleResponse.success("Order report retrieved successfully.", reports));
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
        return ResponseEntity.ok(SingleResponse.success("Order report retrieved successfully.", reports));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<SingleResponse<OrderDetailResponse>> getOrderDetail(@PathVariable UUID orderId) {
        return ResponseEntity.ok(SingleResponse.success("Transcript generate successfully",orderService.getOrderDetail(orderId)));
    }
}
