package com.it_tola.tola_store.controller;

import com.it_tola.tola_store.data.SingleResponse;
import com.it_tola.tola_store.dto.SubscriptionDto;
import com.it_tola.tola_store.service.PushNotificationService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/push")
@AllArgsConstructor
public class PushController {

    private final PushNotificationService pushNotificationService;

    @GetMapping("/public-key")
    public ResponseEntity<SingleResponse<String>> getPublicKey() {
        return ResponseEntity.ok(SingleResponse.success("Genderate Public Key Successfully",pushNotificationService.getPublicKey()));
    }

    @PostMapping("/subscribe")
    public ResponseEntity<SingleResponse<Void>> subscribe(@RequestBody SubscriptionDto dto) {
        pushNotificationService.subscribe(dto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@RequestParam String endpoint) {
        pushNotificationService.unsubscribe(endpoint);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/send")
    public ResponseEntity<String> send(@RequestParam String message) {
        return ResponseEntity.ok(pushNotificationService.sendToAll(message));
    }
}