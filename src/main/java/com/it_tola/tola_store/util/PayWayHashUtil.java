package com.it_tola.tola_store.util;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
public final class PayWayHashUtil {

    private PayWayHashUtil() {
    }

    public static String hmacSha512(String data, String secretKey) {

        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKeySpec =
                    new SecretKeySpec(
                            secretKey.getBytes(StandardCharsets.UTF_8),
                            "HmacSHA512"
                    );
            mac.init(secretKeySpec);
            byte[] result = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder()
                    .encodeToString(result);
        } catch (Exception e) {
             log.error("HMAC generation failed. secretKey present: {}, data present: {}", secretKey != null && !secretKey.isEmpty(), data != null, e);
             throw new IllegalStateException("Unable to generate PayWay HMAC", e);
    }
    }

    public static boolean secureEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static String callbackSignature(Map<String, Object> body, String secretKey) {

        Map<String, Object> sorted = new TreeMap<>(body);
        StringBuilder beforeHash = new StringBuilder();
        for (Object value : sorted.values()) {
            if (value != null) {beforeHash.append(value);}
        }

        return hmacSha512(
                beforeHash.toString(),
                secretKey
        );
    }

    public static String extractQrPayloadFromDeeplink(String deeplink) {
        if (deeplink == null) return null;

        int idx = deeplink.indexOf("qrcode=");
        if (idx == -1) return null;

        String encoded = deeplink.substring(idx + "qrcode=".length());
        // strip any trailing query params, if ever present
        int amp = encoded.indexOf('&');
        if (amp != -1) encoded = encoded.substring(0, amp);
        return java.net.URLDecoder.decode(encoded, java.nio.charset.StandardCharsets.UTF_8);
    }
}