package com.threatintelligence.dto;

public record ThreatIndicator(
        String indicatorValue,
        String indicatorType,
        String severity,
        Double confidenceScore,
        Integer eventCount,
        Integer detectionCount,
        ThreatMetadata metadata
) {}