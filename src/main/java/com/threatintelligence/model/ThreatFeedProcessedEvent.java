package com.threatintelligence.model;

public record ThreatFeedProcessedEvent(
        String providerCode,
        String sourceType,
        int indicatorsCount,
        double trustScore,
        String timestamp
) {}