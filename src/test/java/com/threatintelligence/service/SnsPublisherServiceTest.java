package com.threatintelligence.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.threatintelligence.model.ThreatFeedProcessedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SnsPublisherServiceTest {

    @Mock
    private SnsClient snsClient;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private SnsPublisherService publisher;

    @Test
    void shouldPublishThreatFeedProcessedEvent() throws Exception {
        ThreatFeedProcessedEvent event =
                new ThreatFeedProcessedEvent(
                        "CROWDSTRIKE",
                        "COMMERCIAL_FEED",
                        10,
                        91.0,
                        "now"
                );

        when(objectMapper.writeValueAsString(any()))
                .thenReturn("mocked-json");

        publisher.publishEvent(event);

        verify(snsClient).publish(any(PublishRequest.class));
    }
}