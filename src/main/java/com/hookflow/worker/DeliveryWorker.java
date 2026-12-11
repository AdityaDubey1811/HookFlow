package com.hookflow.worker;
import com.hookflow.service.DeliveryProcessingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.OffsetDateTime;
@Component
public class DeliveryWorker {
    private static final Logger log =
            LoggerFactory.getLogger(DeliveryWorker.class);
    @Value("${hookflow.worker.batch-size:10}")
    private int batchSize;
    @Value("${hookflow.worker.processing-timeout-minutes:5}")
    private int processingTimeoutMinutes;
    @Value("${hookflow.worker.recovery-batch-size:10}")
    private int recoveryBatchSize;
    private final DeliveryProcessingService deliveryProcessingService;
    public DeliveryWorker(DeliveryProcessingService deliveryProcessingService){
        this.deliveryProcessingService = deliveryProcessingService;
    }
    @Scheduled(fixedDelayString = "${hookflow.worker.fixed-delay:5000}")
    public void processDeliveries() {
        if (recoveryBatchSize <= 0) {
            throw new IllegalArgumentException(
                    "Recovery batch size must be greater than zero"
            );
        }
        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Worker batch size must be greater than zero"
            );
        }
        if (processingTimeoutMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Processing timeout must be greater than zero"
            );
        }
        log.info("Starting scheduled delivery processing");
        OffsetDateTime cutoffTime =
                OffsetDateTime.now().minusMinutes(processingTimeoutMinutes);
        deliveryProcessingService.recoverStaleDeliveries(cutoffTime,recoveryBatchSize);
        deliveryProcessingService.processBatch(batchSize);
    }
}
