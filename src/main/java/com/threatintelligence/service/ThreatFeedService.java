package com.threatintelligence.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.threatintelligence.dto.SqsMessage;
import com.threatintelligence.dto.ThreatFeed;
import com.threatintelligence.model.ThreatFeedProcessedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.LocalDateTime;

@Service
public class ThreatFeedService {

    private static final Logger log = LoggerFactory.getLogger(ThreatFeedService.class);

    @Value("${aws.s3.bucket}")
    private String bucketName;

    private final ObjectMapper objectMapper;
    private final S3Service s3Service;
    private final ThreatFeedPersistenceService threatFeedPersistenceService;
    private final SnsPublisherService snsPublisherService;

    public ThreatFeedService(
            ObjectMapper objectMapper,
            S3Service s3Service,
            ThreatFeedPersistenceService threatFeedPersistenceService,
            SnsPublisherService snsPublisherService
    ) {
        this.objectMapper = objectMapper;
        this.s3Service = s3Service;
        this.threatFeedPersistenceService = threatFeedPersistenceService;
        this.snsPublisherService = snsPublisherService;
    }

    public void processMessage(String message) {
        try {
            SqsMessage sqsMessage = objectMapper.readValue(message, SqsMessage.class);
            validateSqsMessage(sqsMessage);

            try (InputStream inputStream = s3Service.downloadFile(bucketName, sqsMessage.s3Key())) {
                ThreatFeed threatFeed = objectMapper.readValue(inputStream, ThreatFeed.class);
                validateThreatFeed(threatFeed);

                log.info("Processing threat feed from provider: {}", threatFeed.provider().providerCode());

                threatFeedPersistenceService.persistThreatFeed(threatFeed);

                ThreatFeedProcessedEvent event = new ThreatFeedProcessedEvent(
                        threatFeed.provider().providerCode(),
                        threatFeed.provider().sourceType(),
                        threatFeed.indicators().size(),
                        threatFeed.trustScore(),
                        LocalDateTime.now().toString()
                );

                snsPublisherService.publishEvent(event);
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to process threat feed", e);
        }
    }

    private void validateSqsMessage(SqsMessage message) {
        if (message == null || message.s3Key() == null || message.s3Key().isBlank()) {
            throw new IllegalArgumentException("Invalid SQS message: missing s3Key");
        }
    }

    private void validateThreatFeed(ThreatFeed feed) {
        if (feed.provider() == null) {
            throw new IllegalArgumentException("Missing threat provider");
        }

        if (feed.indicators() == null || feed.indicators().isEmpty()) {
            throw new IllegalArgumentException("No threat indicators found");
        }

        if (feed.trustScore() == null || feed.trustScore() <= 0) {
            throw new IllegalArgumentException("Invalid provider trust score");
        }
    }
}