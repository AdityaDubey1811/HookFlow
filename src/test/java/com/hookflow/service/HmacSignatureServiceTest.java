package com.hookflow.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
class HmacSignatureServiceTest {

    @Test
    void shouldGenerateCorrectHmacSha256Signature() {
        HmacSignatureService service = new HmacSignatureService();

        String payload = "what do ya want for nothing?";
        String secret = "Jefe";
        String expectedSignature =
                "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843";
        String actualSignature =
                service.generateSignature(payload, secret);

        assertEquals(expectedSignature, actualSignature);
    }
    @Test
    void shouldGenerateExpectedHmacSignature() {
        HmacSignatureService service = new HmacSignatureService();
        String signature = service.generateSignature(
                "{\"event\":\"test\"}",
                "my-secret"
        );
        assertEquals(
                "db19ade732a03c3afa2741a1446be2134fc8f7c65eaa39be5ad40d82d79cb7c7",
                signature
        );
    }
    @Test
    void shouldGenerateDifferentSignaturesForDifferentPayloads() {
        HmacSignatureService service = new HmacSignatureService();

        String signature1 = service.generateSignature(
                "{\"event\":\"test\"}",
                "my-secret"
        );
        String signature2 = service.generateSignature(
                "{\"event\":\"updated\"}",
                "my-secret"
        );
        assertNotEquals(signature1, signature2);
    }
    @Test
    void shouldGenerateDifferentSignaturesForDifferentSecrets() {
        HmacSignatureService service = new HmacSignatureService();

        String signature1 = service.generateSignature(
                "{\"event\":\"test\"}",
                "my-secret"
        );
        String signature2 = service.generateSignature(
                "{\"event\":\"test\"}",
                "another-secret"
        );
        assertNotEquals(signature1, signature2);
    }
    @Test
    void shouldRejectBlankSecret() {
        HmacSignatureService service = new HmacSignatureService();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateSignature(
                        "{\"event\":\"test\"}",
                        " "
                )
        );
    }
    @Test
    void shouldRejectNullSecret() {
        HmacSignatureService service = new HmacSignatureService();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateSignature(
                        "{\"event\":\"test\"}",
                        null
                )
        );
    }
    @Test
    void shouldRejectNullPayload() {
        HmacSignatureService service = new HmacSignatureService();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateSignature(
                        null,
                        "my-secret"
                )
        );
    }
    @Test
    void shouldVerifyValidSignature() {
        HmacSignatureService service = new HmacSignatureService();

        String payload = "{\"event\":\"test\"}";
        String secret = "my-secret";

        String signature =
                service.generateSignature(payload, secret);

        assertTrue(
                service.verifySignature(
                        payload,
                        secret,
                        signature
                )
        );
    }
    @Test
    void shouldRejectInvalidSignature() {
        HmacSignatureService service = new HmacSignatureService();

        assertFalse(
                service.verifySignature(
                        "{\"event\":\"test\"}",
                        "my-secret",
                        "invalid-signature"
                )
        );
    }
    @Test
    void shouldRejectSignatureGeneratedWithDifferentSecret() {
        HmacSignatureService service = new HmacSignatureService();

        String payload = "{\"event\":\"test\"}";
        String signature = service.generateSignature(
                payload,
                "my-secret"
        );
        assertFalse(
                service.verifySignature(
                        payload,
                        "another-secret",
                        signature
                )
        );
    }
    @Test
    void shouldRejectNullSignature() {
        HmacSignatureService service = new HmacSignatureService();

        assertFalse(
                service.verifySignature(
                        "{\"event\":\"test\"}",
                        "my-secret",
                        null
                )
        );
    }
    @Test
    void shouldGenerateDifferentSignaturesForDifferentTimestamps() {
        HmacSignatureService service = new HmacSignatureService();

        String payload = "{\"event\":\"test\"}";
        String secret = "my-secret";
        String signature1 = service.generateSignature(
                "2026-12-18T10:00:00Z" + "." + payload, secret
        );
        String signature2 = service.generateSignature(
                "2026-12-18T10:01:00Z" + "." + payload, secret
        );

        assertNotEquals(signature1, signature2);
    }
    @Test
    void shouldVerifySignatureWithTimestampAndPayload() {
        HmacSignatureService service = new HmacSignatureService();

        String timestamp = "2026-12-18T10:00:00Z";
        String payload = "{\"event\":\"test\"}";
        String secret = "my-secret";
        String signature = service.generateSignature(
                timestamp + "." + payload, secret
        );

        assertTrue(service.verifySignature(
                timestamp + "." + payload, secret, signature
        ));
    }
    @Test
    void shouldRejectSignatureWhenTimestampIsModified() {
        HmacSignatureService service = new HmacSignatureService();

        String timestamp = "2026-12-18T10:00:00Z";
        String modifiedTimestamp = "2026-12-18T10:01:00Z";
        String payload = "{\"event\":\"test\"}";
        String secret = "my-secret";
        String signature = service.generateSignature(
                timestamp + "." + payload, secret
        );

        assertFalse(service.verifySignature(
                modifiedTimestamp + "." + payload, secret, signature
        ));
    }
    @Test
    void shouldRejectSignatureWhenPayloadIsModified() {
        HmacSignatureService service = new HmacSignatureService();

        String timestamp = "2026-12-18T10:00:00Z";
        String payload = "{\"event\":\"test\"}";
        String modifiedPayload = "{\"event\":\"modified\"}";
        String secret = "my-secret";
        String signature = service.generateSignature(
                timestamp + "." + payload, secret
        );

        assertFalse(service.verifySignature(
                timestamp + "." + modifiedPayload, secret, signature
        ));
    }
}