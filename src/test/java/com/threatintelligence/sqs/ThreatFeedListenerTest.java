package com.threatintelligence.sqs;

import com.threatintelligence.service.ThreatFeedService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ThreatFeedListenerTest {

    @Mock
    private ThreatFeedService service;

    @InjectMocks
    private ThreatFeedListener listener;

    @Test
    void shouldCallServiceWhenMessageReceived() {
        String message = "{\"s3Key\":\"threat-feeds/test-feed.json\"}";

        listener.handleMessage(message);

        verify(service).processMessage(message);
    }
}