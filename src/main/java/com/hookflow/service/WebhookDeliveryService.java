package com.hookflow.service;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.MediaType;
import com.hookflow.entity.Delivery;
import com.hookflow.repository.DeliveryRepository;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.transaction.annotation.Transactional;
import com.hookflow.service.DeliveryPersistenceService;
import com.hookflow.config.RetryConfig;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.hookflow.service.HmacSignatureService;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
@Service
public class WebhookDeliveryService {
    private static final Logger log =
            LoggerFactory.getLogger(WebhookDeliveryService.class);
    private final RestClient restClient;
    private final DeliveryRepository deliveryRepository;
    private final DeliveryPersistenceService deliveryPersistenceService;
    private final RetryConfig retryConfig;
    private final HmacSignatureService hmacSignatureService;
    public WebhookDeliveryService(RestClient restClient,
                                  DeliveryRepository deliveryRepository,
                                  DeliveryPersistenceService deliveryPersistenceService,
                                  RetryConfig retryConfig,
                                  HmacSignatureService hmacSignatureService){
        this.restClient = restClient;
        this.deliveryRepository = deliveryRepository;
        this.deliveryPersistenceService = deliveryPersistenceService;
        this.retryConfig = retryConfig;
        this.hmacSignatureService = hmacSignatureService;
    }
    public int sendWebhook(String targetUrl, String payload,String secret) {
        String timestamp = OffsetDateTime.now(ZoneOffset.UTC).toString();

        String signature = hmacSignatureService.generateSignature(
                timestamp + "." + payload,
                secret
        );
        return restClient.post()
                .uri(targetUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-HookFlow-Signature", "sha256=" + signature)
                .header("X-HookFlow-Timestamp", OffsetDateTime.now().toString())
                .header("X-HookFlow-Timestamp", timestamp)
                .body(payload)
                .retrieve()
                .toBodilessEntity()
                .getStatusCode()
                .value();
    }
    public int deliver(Delivery delivery) {

        String targetUrl = delivery.getEndpoint().getUrl();
        String payload = delivery.getEvent().getPayload();
        String secret = delivery.getEndpoint().getSecret();

        return sendWebhook(targetUrl, payload, secret);
    }
    public void deliverAndMarkSuccess(Delivery delivery) {
        delivery.incrementAttemptCount();
        try {
            int httpStatus = deliver(delivery);
            delivery.markAsDelivered();
            delivery.setLastHttpStatus(httpStatus);
        } catch (RestClientResponseException ex) {
            handleFailure(delivery, ex.getStatusCode().value(), ex.getMessage());
        } catch (RestClientException ex) {
            handleFailure(delivery, null, ex.getMessage());
        }
        deliveryPersistenceService.saveDeliveryResult(delivery);
        log.info(
                "Delivery succeeded: id={}, attempts={}, httpStatus={}",
                delivery.getId(),
                delivery.getAttemptCount(),
                delivery.getLastHttpStatus()
        );
    }
    private void handleFailure(
            Delivery delivery,
            Integer httpStatus,
            String error) {
        delivery.markAsFailed(httpStatus, error);
        if (delivery.getAttemptCount() < RetryConfig.MAX_ATTEMPTS) {
            long delay = retryConfig.calculateRetryDelaySeconds(
                    delivery.getAttemptCount()
            );
            delivery.scheduleRetry(
                    OffsetDateTime.now().plusSeconds(delay),
                    error
            );
        }
        log.warn(
                "Delivery failed: id={}, attempts={}, httpStatus={}, error={}",
                delivery.getId(),
                delivery.getAttemptCount(),
                httpStatus,
                error
        );
    }
}
