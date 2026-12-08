package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Mapper.OrderIteamMapper;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.OrderMapper;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.ReportOrderMapper;
import com.tola.rupp.kh.store.SkinCareStore.Repository.*;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.*;
import com.tola.rupp.kh.store.SkinCareStore.audit.annotation.Auditable;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.Role;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.OrderItemDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.ReportOrderDto;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.OrderDetailResponse;
import com.tola.rupp.kh.store.SkinCareStore.exception.ResourceNotFoundException;
import com.tola.rupp.kh.store.SkinCareStore.service.OrderService;
import com.tola.rupp.kh.store.SkinCareStore.util.GenerateCodeNumber;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemDetailRepository orderItemDetailRepository;
    private final Addressrepository addressRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final GenerateCodeNumber generateCodeNumber;
    private final OrderMapper orderMapper;
    private final ReportOrderMapper reportOrderMapper;
    private final OrderIteamMapper orderIteamMapper;
    private final PaymentRepository paymentRepository;

    @Override
    @Transactional
    @Auditable(actions = AuditActions.CREATE, module = "ORDER", description = "Created Order")
    public OrderDto orderProduct(OrderDto orderDto) {
        User user = userRepository
                .findById(orderDto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User"));

        Order order = new Order();
        order.setUser(user);
        order.setOrderStatus(OrderStatus.PENDING);
        order.setIsActive(true);
        order.setOrderNumber(generateCodeNumber.getCodeNumber());
        order.setCreatedAt(LocalDate.now());
        order.setUpdatedAt(LocalDate.now());
        order.setTotalAmount(BigDecimal.ZERO);

        Order savedOrder = orderRepository.save(order);

        List<OrderItemDetail> items = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (OrderItemDto itemReq : orderDto.getOrderItems()) {
            Product product = productRepository
                    .findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product"));

            int quantity = 1;
            BigDecimal lineTotal = product.getSalePrice()
                    .multiply(BigDecimal.valueOf(quantity));

            OrderItemId itemId = new OrderItemId(savedOrder.getId(), product.getId());

            OrderItemDetail detail = OrderItemDetail.builder()
                    .id(itemId)
                    .order(savedOrder)
                    .product(product)
                    .quantity(quantity)
                    .totalPrice(lineTotal)
                    .build();

            items.add(detail);
            totalAmount = totalAmount.add(lineTotal);
        }

        orderItemDetailRepository.saveAll(items);

        savedOrder.setTotalAmount(totalAmount);
        savedOrder.setOrderItemDetails(items);
        Order finalOrder = orderRepository.save(savedOrder);

        return orderMapper.toDto(finalOrder);
    }

    @Override
    public List<OrderDto> orderProducts(OrderDto orderDto) {
        return List.of();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReportOrderDto> getOrderReport() {
        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        Map<UUID, Addresses> defaultAddresses = loadDefaultAddresses(orders);

        return mapOrdersToReport(orders, defaultAddresses);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReportOrderDto> findByUserOrderReport(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + userId
                ));

        // Admins see all orders
        if (user.getRole() == Role.ROLE_ADMIN || user.getRole() == Role.ROLE_SUPER_ADMIN) {
            return getOrderReport();
        }

        List<Order> orders = orderRepository.findByUser_IdOrderByCreatedAtDesc(user.getId());
        Map<UUID, Addresses> defaultAddresses = loadDefaultAddresses(orders);

        return mapOrdersToReport(orders, defaultAddresses);
    }

    @Override
    @Transactional
    @Auditable(actions = AuditActions.UPDATE, module = "ORDER", description = "Updated Order Status")
    public Order updateStatusOrder(UUID id, Order order) {
        Order existing = orderRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        existing.setOrderStatus(order.getOrderStatus());
        return orderRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));

        Payment payment = paymentRepository
                .findFirstByOrder_IdOrderByCreatedAtDesc(orderId)
                .orElse(null);

        return orderIteamMapper.toOrderDetailResponse(order, payment);
    }

    // ── Private helpers ─────────────────────────────────────────────

    /**
     * Batch-loads the default address for every distinct user in the given orders.
     * Returns a Map keyed by userId → their default Addresses entity.
     */
    private Map<UUID, Addresses> loadDefaultAddresses(List<Order> orders) {
        Set<UUID> userIds = orders.stream()
                .map(Order::getUser)
                .filter(Objects::nonNull)
                .map(User::getId)
                .collect(Collectors.toSet());

        if (userIds.isEmpty()) {
            return Map.of();
        }

        return addressRepository.findDefaultByUserIds(userIds).stream()
                .collect(Collectors.toMap(
                        a -> a.getUser().getId(),
                        Function.identity(),
                        (first, _) -> first   // keep the first if a user somehow has two defaults
                ));
    }

    /**
     * Maps a list of orders into flat ReportOrderDto rows, one per order-item,
     * enriched with payment and address data.
     */
    private List<ReportOrderDto> mapOrdersToReport(List<Order> orders,
                                                    Map<UUID, Addresses> defaultAddresses) {
        return orders.stream()
                .flatMap(order -> {
                    Payment payment = order.getPayment();
                    Addresses address = order.getUser() != null
                            ? defaultAddresses.get(order.getUser().getId())
                            : null;

                    return order.getOrderItemDetails().stream()
                            .map(item -> reportOrderMapper.toDto(order, item, payment, address));
                })
                .toList();
    }
}
