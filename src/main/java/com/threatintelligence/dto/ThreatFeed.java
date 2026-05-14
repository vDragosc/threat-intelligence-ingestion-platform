package com.threatintelligence.dto;

import java.util.List;

public record ThreatFeed(
        ThreatProvider provider,
        List<ThreatIndicator> indicators,
        Double trustScore
) {}