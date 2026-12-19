package com.it_tola.tola_store.util;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
public class GenerateCodeNumber {

    private static final String PREFIX = "TLK";

    private final SecureRandom random = new SecureRandom();

    public String getCodeNumber() {
        return generateCode();
    }

    public String generateCodeGetWay() {
        return generateCode();
    }

    private String generateCode() {
        int number = random.nextInt(1_000_000);
        return PREFIX + String.format("%06d", number);
    }
}