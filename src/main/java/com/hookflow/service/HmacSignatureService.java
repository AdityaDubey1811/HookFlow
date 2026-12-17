package com.hookflow.service;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
@Service
public class HmacSignatureService {
    public String generateSignature(String payload, String secret) {
        if (payload == null || secret == null || secret.isBlank()) {
            throw new IllegalArgumentException(
                    "Payload and a non-empty secret are required"
            );
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            mac.init(secretKey);
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate HMAC signature", ex);
        }
    }
    public boolean verifySignature(
            String payload,
            String secret,
            String providedSignature
    ) {
        if (providedSignature == null || providedSignature.isBlank()) {
            return false;
        }
        String expectedSignature = generateSignature(payload, secret);
        return java.security.MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8)
        );
    }
}
