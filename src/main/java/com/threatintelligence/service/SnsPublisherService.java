package com.threatintelligence.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.threatintelligence.model.ThreatFeedProcessedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

@Service
public class SnsPublisherService {

    private static final Logger log = LoggerFactory.getLogger(SnsPublisherService.class);

    private final SnsClient snsClient;
    private final ObjectMapper objectMapper;

    @Value("${aws.sns.topic-arn}")
    private String topicArn;

    public SnsPublisherService(SnsClient snsClient, ObjectMapper objectMapper) {
        this.snsClient = snsClient;
        this.objectMapper = objectMapper;
    }

    public void publishEvent(ThreatFeedProcessedEvent event) {
        try {
            String message = objectMapper.writeValueAsString(event);

            PublishRequest request = PublishRequest.builder()
                    .topicArn(topicArn)
                    .message(message)
                    .build();

            snsClient.publish(request);

            log.info("Published threat intelligence event: {}", message);

        } catch (Exception e) {
            throw new RuntimeException("Failed to publish threat intelligence event", e);
        }
    }
}