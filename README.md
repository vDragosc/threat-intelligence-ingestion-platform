# Threat Intelligence Ingestion Platform

A cloud-native, event-driven Spring Boot platform for ingesting cybersecurity threat intelligence feeds from S3, processing them asynchronously through SQS, persisting normalized indicators in PostgreSQL, and publishing downstream events through SNS.

The project demonstrates backend engineering patterns commonly used in distributed systems:

- asynchronous processing
- decoupled messaging
- S3-based file ingestion
- PostgreSQL persistence
- SNS fanout architecture
- Dead Letter Queue handling
- retry-oriented processing
- local AWS simulation with LocalStack

---

## Architecture

```text
Threat Feed JSON
        ↓
Amazon S3
        ↓
SQS Ingestion Queue
        ↓
Threat Feed Processor
        ↓
PostgreSQL
        ↓
SNS Topic
        ↓
Downstream Queues
```

---

## Core Flow

1. A message containing an `s3Key` is sent to the ingestion queue.
2. The application consumes the SQS message.
3. The referenced threat feed file is downloaded from S3.
4. The JSON payload is parsed and validated.
5. Threat providers and indicators are persisted in PostgreSQL.
6. A domain event is published to SNS.
7. SNS distributes the event to downstream queues:
  - `threat-alerts`
  - `threat-analytics`

---

## Tech Stack

- Java 21
- Spring Boot 3
- Spring Cloud AWS
- AWS SDK v2
- PostgreSQL
- JdbcTemplate
- Docker Compose
- LocalStack
- JUnit 5
- Mockito
- Gradle

---

## Local Infrastructure

The local environment is provisioned using Docker Compose and LocalStack.

Created resources:

```text
S3 bucket:
- threat-intelligence-bucket

SQS queues:
- threat-intelligence-ingestion
- threat-intelligence-dlq
- threat-alerts
- threat-analytics

SNS topic:
- threat-intelligence-events

PostgreSQL:
- database: threatdb
- user: threatuser
- password: threatpass
```

---

## Sample SQS Message

```json
{
  "s3Key": "threat-feeds/threat-feed-1.json"
}
```

---

## Sample Threat Feed File

```json
{
  "provider": {
    "providerCode": "CROWDSTRIKE",
    "sourceType": "COMMERCIAL_FEED",
    "name": "CrowdStrike Threat Intelligence"
  },
  "trustScore": 91.0,
  "indicators": [
    {
      "indicatorValue": "185.22.33.11",
      "indicatorType": "IP",
      "severity": "HIGH",
      "confidenceScore": 87.0,
      "eventCount": 69,
      "detectionCount": 179,
      "metadata": {
        "riskScore": 55
      }
    }
  ]
}
```

---

## Database Model

### `threat_provider`

Stores metadata about the threat intelligence provider.

```text
id
provider_code
name
source_type
trust_score
last_update
```

### `threat_indicator`

Stores normalized indicators of compromise.

```text
threat_provider_id
indicator_value
indicator_type
severity
confidence_score
first_seen
last_seen
description
```

---

## Reliability Features

### Dead Letter Queue

The ingestion queue is configured with a DLQ:

```text
threat-intelligence-dlq
```

If message processing fails repeatedly, the message is moved to the DLQ after the configured receive count is exceeded.

### SNS Fanout

Processed threat feed events are published to:

```text
threat-intelligence-events
```

The SNS topic fans out messages to:

```text
threat-alerts
threat-analytics
```

This models decoupled downstream consumers such as alerting, analytics, SIEM connectors, or audit pipelines.

---

## Running Locally

Start the local infrastructure:

```powershell
docker compose up --build
```

Run the Spring Boot application from your IDE or using Gradle.

---

## Testing the Flow

Upload a sample threat feed to S3:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 s3 cp sample-data/threat-feed-1.json s3://threat-intelligence-bucket/threat-feeds/threat-feed-1.json
```

Send an ingestion message to SQS:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs send-message --queue-url http://localhost:4566/000000000000/threat-intelligence-ingestion --message-body file://sample-data/messages/message.json
```

Check downstream SNS fanout messages:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs receive-message --queue-url http://localhost:4566/000000000000/threat-alerts --max-number-of-messages 10
```

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs receive-message --queue-url http://localhost:4566/000000000000/threat-analytics --max-number-of-messages 10
```

---

## Running Tests

```powershell
./gradlew test
```

---

## Project Purpose

This project is designed as a backend engineering portfolio project focused on distributed systems and cloud-native processing patterns.

It demonstrates how to build an asynchronous ingestion pipeline with AWS messaging services, PostgreSQL persistence, failure isolation, and downstream event distribution.