package com.threatintelligence.sqs;

import com.threatintelligence.service.ThreatFeedService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ThreatFeedListener {

    private static final Logger log = LoggerFactory.getLogger(ThreatFeedListener.class);

    private final ThreatFeedService threatFeedService;

    public ThreatFeedListener(ThreatFeedService threatFeedService) {
        this.threatFeedService = threatFeedService;
    }

    @SqsListener("${aws.sqs.input-queue}")
    public void handleMessage(String message) {
        try {
            log.info("Received threat feed ingestion message: {}", message);
            threatFeedService.processMessage(message);
        } catch (Exception e) {
            log.error("Failed to process threat feed ingestion message", e);
            throw e;
        }
    }
}