package com.it_tola.tola_store.dto.response;

import com.it_tola.tola_store.common.enums.PaymentMethod;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class CashPaymentResponse {

    private UUID paymentId;
    private UUID orderId;
    String orderNumber;
    BigDecimal total;
    BigDecimal cashReceived;
    BigDecimal changeReturned;
    String status;
    LocalDateTime paidDate;
    private PaymentMethod paymentMethod;

    public CashPaymentResponse(UUID paymentId, UUID orderId, String orderNumber, BigDecimal total, BigDecimal cashReceived, BigDecimal changeReturned, String status, LocalDateTime paidAt) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.total = total;
        this.cashReceived = cashReceived;
        this.changeReturned = changeReturned;
        this.status = status;
        this.paidDate = paidAt;
        this.paymentMethod = PaymentMethod.CASH;
    }
}
