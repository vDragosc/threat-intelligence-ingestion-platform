package com.threatintelligence.service;

import com.threatintelligence.dto.ThreatFeed;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ThreatFeedPersistenceService {

    private final JdbcTemplate jdbcTemplate;

    public ThreatFeedPersistenceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void persistThreatFeed(ThreatFeed feed) {
        Long providerId = upsertThreatProvider(feed);

        jdbcTemplate.update(
                "DELETE FROM threat_indicator WHERE threat_provider_id = ?",
                providerId
        );

        batchInsertIndicators(feed, providerId);
    }

    private Long upsertThreatProvider(ThreatFeed feed) {
        List<Long> ids = findProviderIds(feed);

        if (ids.isEmpty()) {
            return insertProvider(feed);
        }

        return updateProvider(ids.get(0), feed);
    }

    private List<Long> findProviderIds(ThreatFeed feed) {
        return jdbcTemplate.query(
                "SELECT id FROM threat_provider WHERE provider_code = ?",
                (rs, rowNum) -> rs.getLong("id"),
                feed.provider().providerCode()
        );
    }

    private Long insertProvider(ThreatFeed feed) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO threat_provider
                (provider_code, name, source_type, trust_score, last_update)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                feed.provider().providerCode(),
                feed.provider().name(),
                feed.provider().sourceType(),
                feed.trustScore(),
                LocalDateTime.now()
        );
    }

    private Long updateProvider(Long id, ThreatFeed feed) {
        jdbcTemplate.update(
                """
                UPDATE threat_provider
                SET trust_score = ?, last_update = ?
                WHERE id = ?
                """,
                feed.trustScore(),
                LocalDateTime.now(),
                id
        );

        return id;
    }

    private void batchInsertIndicators(ThreatFeed feed, Long providerId) {
        String sql = """
                INSERT INTO threat_indicator
                (threat_provider_id, indicator_value, indicator_type, severity, confidence_score, first_seen, last_seen, description)
                VALUES (?, ?, ?::indicator_type, ?::severity_level, ?, ?, ?, ?)
                """;

        jdbcTemplate.batchUpdate(
                sql,
                feed.indicators(),
                feed.indicators().size(),
                (ps, indicator) -> {
                    LocalDateTime now = LocalDateTime.now();

                    ps.setLong(1, providerId);
                    ps.setString(2, indicator.indicatorValue());
                    ps.setString(3, indicator.indicatorType());
                    ps.setString(4, indicator.severity());
                    ps.setDouble(5, indicator.confidenceScore());
                    ps.setObject(6, now);
                    ps.setObject(7, now);
                    ps.setString(8, "eventCount=" + indicator.eventCount()
                            + ", detectionCount=" + indicator.detectionCount()
                            + ", riskScore=" + indicator.metadata().riskScore());
                }
        );
    }
}