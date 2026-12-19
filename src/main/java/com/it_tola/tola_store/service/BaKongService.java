package com.it_tola.tola_store.service;

import com.it_tola.tola_store.dto.BaKongDto;
import com.it_tola.tola_store.dto.request.CashPaymentRequest;
import com.it_tola.tola_store.dto.response.CashPaymentResponse;
import kh.gov.nbc.bakong_khqr.model.IndividualInfo;

import java.io.Serializable;
import java.util.Map;

public interface BaKongService {

    Map<String, Serializable> generateQrCode(BaKongDto dto);

    Map<String, Object> checkPayment(String md5);

    IndividualInfo builderIndividualInfo(BaKongDto dto);

    CashPaymentResponse payByCash(CashPaymentRequest cashPaymentRequest);

}