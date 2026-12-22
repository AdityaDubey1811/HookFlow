package com.hookflow.service;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import com.hookflow.service.HmacSignatureService;
import com.hookflow.service.WebhookSignatureVerificationService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
public class WebhookSignatureVerificationServiceTest {
    @Test
    void shouldRejectExpiredTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC)
                .minusMinutes(10)
                .toString();

        assertFalse(service.isTimestampValid(timestamp));
    }
    @Test
    void shouldRejectFutureTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC)
                .plusMinutes(10)
                .toString();

        assertFalse(service.isTimestampValid(timestamp));
    }
    @Test
    void shouldRejectMalformedTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = "not-a-valid-timestamp";

        assertFalse(service.isTimestampValid(timestamp));
    }
    @Test
    void shouldRejectNullTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        assertFalse(service.isTimestampValid(null));
    }
    @Test
    void shouldAcceptValidTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();

        assertTrue(service.isTimestampValid(timestamp));
    }
    @Test
    void shouldAcceptValidWebhookSignature() {
        HmacSignatureService hmacService = new HmacSignatureService();
        WebhookSignatureVerificationService verificationService =
                new WebhookSignatureVerificationService(hmacService);
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String payload = "{\"event\":\"payment.completed\"}";
        String secret = "my-secret";
        String signature = "sha256=" + hmacService.generateSignature(
                timestamp + "." + payload, secret
        );
        assertTrue(verificationService.verifyWebhookSignature(
                timestamp, payload, secret, signature
        ));
    }
    @Test
    void shouldRejectInvalidWebhookSignature() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String payload = "{\"event\":\"payment.completed\"}";
        String secret = "my-secret";
        assertFalse(service.verifyWebhookSignature(
                timestamp,
                payload,
                secret,
                "sha256=invalid-signature"
        ));
    }
    @Test
    void shouldRejectModifiedPayload() {
        HmacSignatureService hmacService = new HmacSignatureService();
        WebhookSignatureVerificationService verificationService =
                new WebhookSignatureVerificationService(hmacService);
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String originalPayload = "{\"event\":\"payment.completed\"}";
        String modifiedPayload = "{\"event\":\"payment.failed\"}";
        String secret = "my-secret";

        String signature = "sha256=" + hmacService.generateSignature(
                timestamp + "." + originalPayload, secret
        );
        assertFalse(verificationService.verifyWebhookSignature(
                timestamp,
                modifiedPayload,
                secret,
                signature
        ));
    }
    @Test
    void shouldRejectIncorrectSecret() {
        HmacSignatureService hmacService = new HmacSignatureService();
        WebhookSignatureVerificationService verificationService =
                new WebhookSignatureVerificationService(hmacService);

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String payload = "{\"event\":\"payment.completed\"}";

        String signature = "sha256=" + hmacService.generateSignature(
                timestamp + "." + payload, "correct-secret"
        );
        assertFalse(verificationService.verifyWebhookSignature(
                timestamp,
                payload,
                "wrong-secret",
                signature
        ));
    }
    @Test
    void shouldRejectMissingSignature() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String payload = "{\"event\":\"payment.completed\"}";

        assertFalse(service.verifyWebhookSignature(
                timestamp, payload, "my-secret", null
        ));
    }
    @Test
    void shouldRejectMalformedSignatureHeader() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        String payload = "{\"event\":\"payment.completed\"}";

        assertFalse(service.verifyWebhookSignature(
                timestamp,
                payload,
                "my-secret",
                "invalid-prefix=abc123"
        ));
    }
    @Test
    void shouldRejectNullPayload() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();

        assertFalse(service.verifyWebhookSignature(
                timestamp, null, "my-secret", "sha256=abc123"
        ));
    }

    @Test
    void shouldRejectNullSecret() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();

        assertFalse(service.verifyWebhookSignature(
                timestamp, "{\"event\":\"test\"}", null, "sha256=abc123"
        ));
    }

    @Test
    void shouldRejectBlankSecret() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );

        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();

        assertFalse(service.verifyWebhookSignature(
                timestamp, "{\"event\":\"test\"}", " ", "sha256=abc123"
        ));
    }
    @Test
    void shouldRejectExpiredWebhookSignature() {
        HmacSignatureService hmacService = new HmacSignatureService();
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(hmacService);
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC)
                .minusMinutes(10)
                .toString();
        String payload = "{\"event\":\"payment.completed\"}";
        String secret = "my-secret";

        String signature = "sha256=" + hmacService.generateSignature(
                timestamp + "." + payload, secret
        );
        assertFalse(service.verifyWebhookSignature(
                timestamp, payload, secret, signature
        ));
    }
    @Test
    void shouldRejectFutureDatedWebhookSignature() {
        HmacSignatureService hmacService = new HmacSignatureService();
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(hmacService);
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC)
                .plusMinutes(10)
                .toString();
        String payload = "{\"event\":\"payment.completed\"}";
        String secret = "my-secret";
        String signature = "sha256=" + hmacService.generateSignature(
                timestamp + "." + payload, secret
        );
        assertFalse(service.verifyWebhookSignature(
                timestamp, payload, secret, signature
        ));
    }
    @Test
    void shouldRejectBlankTimestamp() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        assertFalse(service.verifyWebhookSignature(
                " ",
                "{\"event\":\"payment.completed\"}",
                "my-secret",
                "sha256=abc123"
        ));
    }
    @Test
    void shouldRejectBlankSignature() {
        WebhookSignatureVerificationService service =
                new WebhookSignatureVerificationService(
                        new HmacSignatureService()
                );
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();
        assertFalse(service.verifyWebhookSignature(
                timestamp,
                "{\"event\":\"payment.completed\"}",
                "my-secret",
                " "
        ));
    }
}
