package com.threatintelligence.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.threatintelligence.dto.ThreatFeed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThreatFeedParsingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldParseValidThreatFeedJson() throws Exception {
        String json = """
        {
          "provider": {
            "providerCode": "CROWDSTRIKE",
            "sourceType": "COMMERCIAL_FEED",
            "name": "CrowdStrike Threat Intelligence"
          },
          "trustScore": 91.0,
          "indicators": []
        }
        """;

        ThreatFeed feed = objectMapper.readValue(json, ThreatFeed.class);

        assertEquals("CROWDSTRIKE", feed.provider().providerCode());
        assertEquals(91.0, feed.trustScore());
    }
}