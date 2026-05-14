-- 1. Create indicator_type enum safely
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'indicator_type') THEN
CREATE TYPE indicator_type AS ENUM ('IP', 'DOMAIN', 'URL', 'FILE_HASH', 'EMAIL');
END IF;
END$$;

-- 2. Create severity enum safely
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'severity_level') THEN
CREATE TYPE severity_level AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL');
END IF;
END$$;

-- 3. Create threat_provider table
CREATE TABLE IF NOT EXISTS threat_provider (
    id SERIAL PRIMARY KEY,
    provider_code VARCHAR(32) NOT NULL,
    name VARCHAR NOT NULL,
    source_type VARCHAR(32),
    trust_score NUMERIC(5, 2),
    last_update TIMESTAMP
    );

-- 4. Create index for provider lookup
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_class c
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE c.relname = 'idx_threat_provider_code'
          AND n.nspname = 'public'
    ) THEN
CREATE INDEX idx_threat_provider_code
    ON threat_provider (provider_code);
END IF;
END$$;

-- 5. Create threat_indicator table
CREATE TABLE IF NOT EXISTS threat_indicator (
    threat_provider_id INTEGER NOT NULL,
    indicator_value VARCHAR(512) NOT NULL,
    indicator_type indicator_type NOT NULL,
    severity severity_level NOT NULL,
    confidence_score NUMERIC(5, 2),
    first_seen TIMESTAMP,
    last_seen TIMESTAMP,
    description VARCHAR,
    PRIMARY KEY (threat_provider_id, indicator_value, indicator_type),
    FOREIGN KEY (threat_provider_id)
    REFERENCES threat_provider(id)
    ON DELETE CASCADE
    );

-- 6. Insert test data into threat_provider if not already present
INSERT INTO threat_provider (provider_code, name, source_type, trust_score, last_update)
SELECT provider_code, name, source_type, trust_score, last_update FROM (VALUES
    ('CROWDSTRIKE', 'CrowdStrike Threat Intelligence', 'COMMERCIAL_FEED', 95.00, CURRENT_TIMESTAMP),
    ('MANDIANT', 'Mandiant Threat Intelligence', 'COMMERCIAL_FEED', 94.00, CURRENT_TIMESTAMP),
    ('ALIENVAULT', 'AlienVault OTX', 'OPEN_SOURCE_FEED', 82.50, CURRENT_TIMESTAMP),
    ('ABUSECH', 'Abuse.ch Malware Intelligence', 'OPEN_SOURCE_FEED', 88.00, CURRENT_TIMESTAMP)
) AS t(provider_code, name, source_type, trust_score, last_update)
WHERE NOT EXISTS (
    SELECT 1
    FROM threat_provider p
    WHERE p.provider_code = t.provider_code
);