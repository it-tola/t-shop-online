package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.service.SecurityKeyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/security")
public class SecurityController {

    private final SecurityKeyService keyService;

    public SecurityController(SecurityKeyService keyService) {
        this.keyService = keyService;
    }

    @GetMapping("/public-key")
    public ResponseEntity<Map<String, String>> getPublicKey() {
        return ResponseEntity.ok(Map.of("publicKey", keyService.getPublicKeyBase64()));
    }
}