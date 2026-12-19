package com.hookflow.service;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

@Service
public class WebhookSignatureVerificationService {
    private final HmacSignatureService hmacSignatureService;

    public WebhookSignatureVerificationService(HmacSignatureService hmacSignatureService) {
        this.hmacSignatureService = hmacSignatureService;
    }
    private static final long MAX_TIMESTAMP_AGE_SECONDS = 300;
    public boolean isTimestampValid(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return false;
        }
        try {
            OffsetDateTime requestTime = OffsetDateTime.parse(timestamp);

            long difference = Math.abs(
                    Duration.between(requestTime, OffsetDateTime.now(ZoneOffset.UTC)).getSeconds()
            );
            return difference <= MAX_TIMESTAMP_AGE_SECONDS;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }
    public boolean verifyWebhookSignature(
            String timestamp,
            String payload,
            String secret,
            String providedSignature) {
        if (!isTimestampValid(timestamp)) {
            return false;
        }
        if (providedSignature == null || !providedSignature.startsWith("sha256=")) {
            return false;
        }

        String signature = providedSignature.substring("sha256=".length());
        if (payload == null || secret == null || secret.isBlank()) {
            return false;
        }
        return hmacSignatureService.verifySignature(
                timestamp + "." + payload,
                secret,
                signature
        );
    }
}
