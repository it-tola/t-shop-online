package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.request.PayWayCallbackRequest;
import com.it_tola.tola_store.dto.request.PayWayPurchaseRequest;
import com.it_tola.tola_store.dto.response.PayWayCheckPaymentResponse;
import com.it_tola.tola_store.dto.response.PayWayCheckTransactionResponse;
import com.it_tola.tola_store.dto.response.PayWayPurchaseResponse;
import com.it_tola.tola_store.dto.response.PayWayQrPurchaseResponse;

import java.util.Map;
import java.util.UUID;

public interface PayWayPaymentService {

    PayWayPurchaseResponse createPurchase(PayWayPurchaseRequest request);

    PayWayQrPurchaseResponse createQrPurchase(PayWayPurchaseRequest request);

    void handleCallback(PayWayCallbackRequest request, Map<String, Object> rawBody, String signature);

    PayWayCheckTransactionResponse checkTransaction(String tranId);

    PayWayCheckPaymentResponse checkPayment(String tranId);

    PayWayCheckPaymentResponse checkPaymentByOrderId(UUID orderId);

    void cancelPayment(UUID orderId);
}
