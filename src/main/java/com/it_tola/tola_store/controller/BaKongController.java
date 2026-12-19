package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.request.CashPaymentRequest;
import com.it_tola.tola_store.dto.response.CashPaymentResponse;
import com.it_tola.tola_store.security.ratelimit.RateLimit;
import com.it_tola.tola_store.dto.BaKongDto;
import com.it_tola.tola_store.service.BaKongService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/krqr")
@RequiredArgsConstructor
public class BaKongController {

    private final BaKongService baKongService;

    @PostMapping("/generateQrcode")
    @RateLimit(capacity = 10, refillTokens = 10, refillSeconds = 3600, keyType = RateLimit.KeyType.USER)
    public ResponseEntity<?> generateQrcode(@RequestBody BaKongDto dto) {
        return ResponseEntity.ok(baKongService.generateQrCode(dto));
    }

    @PostMapping("/checkPayment")
    public ResponseEntity<?> checkPayment(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(
                baKongService.checkPayment(body.get("md5"))
        );
    }

    @PostMapping("/cash")
    public ResponseEntity<SingleResponse<CashPaymentResponse>> payByCash(@Valid @RequestBody CashPaymentRequest cashPaymentRequest){
        CashPaymentResponse cashPaymentResponse = baKongService.payByCash(cashPaymentRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                SingleResponse.<CashPaymentResponse>builder()
                        .success(true)
                        .status(201)
                        .message("Cash payment successful")
                        .data(cashPaymentResponse)
                        .timeStamp(LocalDate.now())
                        .build());
    }
}
