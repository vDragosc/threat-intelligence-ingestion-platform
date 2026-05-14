package com.threatintelligence.dto;

public record ThreatProvider(
        String providerCode,
        String sourceType,
        String name
) {}