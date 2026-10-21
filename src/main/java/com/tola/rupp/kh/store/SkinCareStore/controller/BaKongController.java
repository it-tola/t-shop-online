package com.tola.rupp.kh.store.SkinCareStore.controller;

import com.tola.rupp.kh.store.SkinCareStore.security.ratelimit.RateLimit;
import com.tola.rupp.kh.store.SkinCareStore.dto.BaKongDto;
import com.tola.rupp.kh.store.SkinCareStore.service.BaKongService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
}
