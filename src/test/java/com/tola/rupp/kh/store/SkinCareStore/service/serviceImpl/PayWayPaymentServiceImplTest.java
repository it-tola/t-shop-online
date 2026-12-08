package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderItemDetailRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.OrderRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.PaymentRepository;
import com.tola.rupp.kh.store.SkinCareStore.Repository.ProductRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.*;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.OrderStatus;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.PaymentStatus;
import com.tola.rupp.kh.store.SkinCareStore.config.PayWayClient;
import com.tola.rupp.kh.store.SkinCareStore.config.property.AbaPaywayProperties;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayCallbackRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.request.PayWayPurchaseRequest;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckPaymentResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayCheckTransactionResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.dto.response.PayWayQrPurchaseResponse;
import com.tola.rupp.kh.store.SkinCareStore.service.AddToCartService;
import com.tola.rupp.kh.store.SkinCareStore.service.BarCodeService;
import com.tola.rupp.kh.store.SkinCareStore.util.GenerateCodeNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayWayPaymentServiceImplTest {

    @Mock
    private PayWayClient payWayClient;
    @Mock
    private AbaPaywayProperties properties;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private GenerateCodeNumber generateCodeNumber;
    @Mock
    private OrderItemDetailRepository orderItemDetailRepository;
    @Mock
    private BarCodeService barCodeService;
    @Mock
    private AddToCartService addToCartService;

    @InjectMocks
    private PayWayPaymentServiceImpl payWayPaymentService;

    private UUID orderId;
    private Order order;
    private User user;
    private Payment payment;
    private Product product;
    private OrderItemDetail orderItemDetail;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();

        user = User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .build();

        order = Order.builder()
                .id(orderId)
                .orderNumber("ORD-123456")
                .totalAmount(new BigDecimal("50.00"))
                .orderStatus(OrderStatus.PENDING)
                .user(user)
                .build();

        product = Product.builder()
                .id(UUID.randomUUID())
                .name("Hydrating Face Cream")
                .availableStock(10)
                .build();

        orderItemDetail = OrderItemDetail.builder()
                .order(order)
                .product(product)
                .quantity(2)
                .totalPrice(new BigDecimal("50.00"))
                .build();

        payment = Payment.builder()
                .id(UUID.randomUUID())
                .order(order)
                .gatewayTransactionId("GW-10001")
                .amount(new BigDecimal("50.00"))
                .currency("USD")
                .status(PaymentStatus.PENDING)
                .build();
    }

    @Test
    @DisplayName("checkPayment completes payment when PayWay transaction is APPROVED")
    void checkPayment_WhenApproved_CompletesPaymentSuccessfully() {
        when(paymentRepository.findByGatewayTransactionId("GW-10001")).thenReturn(Optional.of(payment));
        when(properties.merchantId()).thenReturn("ec479723");
        when(properties.apiKey()).thenReturn("TEST_API_KEY");

        PayWayCheckTransactionResponse.Data data = new PayWayCheckTransactionResponse.Data(
                0,
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("50.00"),
                "USD",
                "APV-888999",
                "APPROVED",
                "2026-10-26 12:00:00",
                "GW-10001"
        );
        PayWayCheckTransactionResponse.Status status = new PayWayCheckTransactionResponse.Status("0", "Success", "GW-10001");
        PayWayCheckTransactionResponse mockResponse = new PayWayCheckTransactionResponse(data, status);

        when(payWayClient.checkTransaction(anyString(), anyString(), eq("GW-10001"), anyString()))
                .thenReturn(mockResponse);
        when(orderItemDetailRepository.findByIdOrderId(orderId)).thenReturn(List.of(orderItemDetail));

        PayWayCheckPaymentResponse result = payWayPaymentService.checkPayment("GW-10001");

        assertThat(result).isNotNull();
        assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(result.apv()).isEqualTo("APV-888999");
        assertThat(result.message()).isEqualTo("Payment completed successfully");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(product.getAvailableStock()).isEqualTo(8);

        verify(paymentRepository).save(payment);
        verify(orderRepository).save(order);
        verify(addToCartService).clearActiveCartItems(user);
        verify(barCodeService).markBarcodesSold(product.getId(), 2);
        verify(productRepository).save(product);
    }

    @Test
    @DisplayName("checkPayment returns current PAID status without double-completing if already paid")
    void checkPayment_WhenAlreadyPaid_ReturnsStatusImmediately() {
        payment.setStatus(PaymentStatus.PAID);
        payment.setTransactionReference("APV-ALREADY-PAID");
        payment.setPaidAt(LocalDateTime.now());
        order.setOrderStatus(OrderStatus.PAID);

        when(paymentRepository.findByGatewayTransactionId("GW-10001")).thenReturn(Optional.of(payment));

        PayWayCheckPaymentResponse result = payWayPaymentService.checkPayment("GW-10001");

        assertThat(result).isNotNull();
        assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(result.message()).contains("already been completed");

        verifyNoInteractions(payWayClient);
        verifyNoInteractions(barCodeService);
    }

    @Test
    @DisplayName("checkPayment returns PENDING when customer has not completed payment yet")
    void checkPayment_WhenPending_ReturnsPendingResponse() {
        when(paymentRepository.findByGatewayTransactionId("GW-10001")).thenReturn(Optional.of(payment));
        when(properties.merchantId()).thenReturn("ec479723");
        when(properties.apiKey()).thenReturn("TEST_API_KEY");

        PayWayCheckTransactionResponse.Data data = new PayWayCheckTransactionResponse.Data(
                2,
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("50.00"),
                "USD",
                null,
                "PENDING",
                "2026-10-26 12:00:00",
                "GW-10001"
        );
        PayWayCheckTransactionResponse mockResponse = new PayWayCheckTransactionResponse(data, new PayWayCheckTransactionResponse.Status("0", "Pending", "GW-10001"));

        when(payWayClient.checkTransaction(anyString(), anyString(), eq("GW-10001"), anyString()))
                .thenReturn(mockResponse);

        PayWayCheckPaymentResponse result = payWayPaymentService.checkPayment("GW-10001");

        assertThat(result).isNotNull();
        assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(result.message()).contains("pending customer authorization");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    @DisplayName("handleCallback completes payment with authoritative bank verification")
    void handleCallback_WithValidApprovedTransaction_CompletesPayment() {
        when(paymentRepository.findByGatewayTransactionId("GW-10001")).thenReturn(Optional.of(payment));
        when(properties.merchantId()).thenReturn("ec479723");
        when(properties.apiKey()).thenReturn("TEST_API_KEY");

        PayWayCheckTransactionResponse.Data data = new PayWayCheckTransactionResponse.Data(
                0,
                new BigDecimal("50.00"),
                new BigDecimal("50.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("50.00"),
                "USD",
                "APV-CALLBACK-123",
                "APPROVED",
                "2026-10-26 12:00:00",
                "GW-10001"
        );
        PayWayCheckTransactionResponse mockResponse = new PayWayCheckTransactionResponse(data, new PayWayCheckTransactionResponse.Status("0", "Success", "GW-10001"));

        when(payWayClient.checkTransaction(anyString(), anyString(), eq("GW-10001"), anyString()))
                .thenReturn(mockResponse);
        when(orderItemDetailRepository.findByIdOrderId(orderId)).thenReturn(List.of(orderItemDetail));

        PayWayCallbackRequest callbackRequest = new PayWayCallbackRequest(
                "GW-10001",
                "APV-CALLBACK-123",
                "0",
                null,
                new BigDecimal("50.00"),
                "USD",
                new BigDecimal("50.00"),
                "USD",
                new BigDecimal("50.00"),
                BigDecimal.ZERO,
                "2026-10-26 12:00:00",
                "Test",
                "User",
                "test@example.com",
                "012345678",
                "REF-999",
                "ABA",
                "12345678",
                "ABA Bank",
                "ABA Mobile"
        );

        payWayPaymentService.handleCallback(callbackRequest, Map.of("tran_id", "GW-10001", "status", "0"), null);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(product.getAvailableStock()).isEqualTo(8);

        verify(paymentRepository).save(payment);
        verify(orderRepository).save(order);
        verify(addToCartService).clearActiveCartItems(user);
        verify(barCodeService).markBarcodesSold(product.getId(), 2);
    }

    @Test
    @DisplayName("createQrPurchase calls generate-qr JSON API and saves pending payment")
    void createQrPurchase_Success_CallsGenerateQrAndSavesPendingPayment() {
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrder_Id(orderId)).thenReturn(Optional.empty());
        when(generateCodeNumber.generateCodeGetWay()).thenReturn("TLK000048");
        when(properties.merchantId()).thenReturn("ec479723");
        when(properties.apiKey()).thenReturn("TEST_API_KEY");
        when(properties.callbackUrl()).thenReturn("https://example.com/callback");

        PayWayQrPurchaseResponse payWayResponse = new PayWayQrPurchaseResponse(
                null,
                null,
                "000201010212...",
                "abamobilebank://pay",
                null,
                "data:image/png;base64,ABC",
                new PayWayQrPurchaseResponse.Status("0", "Success")
        );
        when(payWayClient.generateQr(any())).thenReturn(payWayResponse);

        PayWayPurchaseRequest request = new PayWayPurchaseRequest(
                orderId, new BigDecimal("50.00"), "USD", "Test", "User", "test@example.com", "012345678", null
        );

        PayWayQrPurchaseResponse result = payWayPaymentService.createQrPurchase(request);

        assertThat(result.orderId()).isEqualTo(orderId);
        assertThat(result.tranId()).isEqualTo("TLK000048");
        assertThat(result.qrString()).isEqualTo("000201010212...");
        assertThat(result.abapayDeeplink()).isEqualTo("abamobilebank://pay");
        assertThat(result.qrImage()).isEqualTo("data:image/png;base64,ABC");
        verify(payWayClient).generateQr(any());
        verify(paymentRepository).saveAndFlush(any(Payment.class));
    }

    @Test
    @DisplayName("createQrPurchase throws 502 Bad Gateway when PayWay returns HTTP error")
    void createQrPurchase_WhenPayWayFails_ThrowsBadGateway() {
        when(orderRepository.findById(orderId)).thenReturn(Optional.of(order));
        when(paymentRepository.findByOrder_Id(orderId)).thenReturn(Optional.empty());
        when(generateCodeNumber.generateCodeGetWay()).thenReturn("TLK000049");
        when(properties.merchantId()).thenReturn("ec479723");
        when(properties.apiKey()).thenReturn("TEST_API_KEY");
        when(properties.callbackUrl()).thenReturn("https://example.com/callback");

        org.springframework.web.client.HttpClientErrorException forbidden =
                org.springframework.web.client.HttpClientErrorException.create(
                        org.springframework.http.HttpStatus.FORBIDDEN,
                        "Forbidden",
                        org.springframework.http.HttpHeaders.EMPTY,
                        "{\"status\":{\"code\":21,\"message\":\"End of API lifetime.\"}}".getBytes(),
                        java.nio.charset.StandardCharsets.UTF_8
                );
        when(payWayClient.generateQr(any())).thenThrow(forbidden);

        PayWayPurchaseRequest request = new PayWayPurchaseRequest(
                orderId, new BigDecimal("50.00"), "USD", "Test", "User", "test@example.com", "012345678", null
        );

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> payWayPaymentService.createQrPurchase(request))
                .isInstanceOf(org.springframework.web.server.ResponseStatusException.class)
                .hasMessageContaining("502 BAD_GATEWAY")
                .hasMessageContaining("End of API lifetime.");
    }
}
