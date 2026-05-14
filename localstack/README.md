# Threat Intelligence Ingestion Platform – Local Development Setup Guide

Welcome! This document explains how to set up the local development environment for the Threat Intelligence Ingestion Platform.

The platform is designed to asynchronously ingest, process and distribute cybersecurity threat intelligence feeds using an event-driven architecture powered by AWS messaging services.

---

# Requirements

Please ensure the following are installed on your machine before starting:

- Java 17+
- Docker Desktop
- Git
- Gradle
- AWS CLI

---

# Project Structure

```text
project-root/
├── docker-compose.yml
├── localstack/
│   ├── custom/
│   ├── Dockerfile
│   ├── init.sh
│   └── README.md
├── sample-data/
│   ├── threat-feed-1.json
│   └── threat-feed-2.json
└── README.md
```

---

# Architecture Overview

The platform uses an asynchronous event-driven ingestion flow:

```text
Threat Feed Upload
        ↓
Amazon S3
        ↓
SQS Ingestion Queue
        ↓
Threat Intelligence Processor
        ↓
PostgreSQL
        ↓
SNS Domain Events
        ↓
Downstream Consumers
```

Downstream consumers are simulated using dedicated SQS queues subscribed to the SNS topic.

---

# Infrastructure Components

The local environment includes:

- PostgreSQL database
- LocalStack AWS environment
- Amazon S3 bucket
- Amazon SQS ingestion queue
- Dead Letter Queue (DLQ)
- Amazon SNS topic
- Downstream analytics and alerts queues

---

# Step-by-Step Setup

## 1. Start the Infrastructure

Open a terminal in the root of the project and run:

```powershell
docker compose up --build
```

This will:

- Start PostgreSQL
- Build and start LocalStack
- Automatically initialize:
  - S3 bucket: `threat-intelligence-bucket`
  - SNS topic: `threat-intelligence-events`
  - SQS ingestion queue: `threat-intelligence-ingestion`
  - Dead Letter Queue: `threat-intelligence-dlq`
  - Downstream queues:
    - `threat-alerts`
    - `threat-analytics`

LocalStack runs on port `4566`.

PostgreSQL runs on port `5432`.

---

# Spring Boot Configuration

Configure the AWS SDK clients to use LocalStack resources.

Example configuration:

```properties
aws.region=us-east-1
aws.endpoint=http://localhost:4566
```

---

# Testing the Platform

## Upload a Threat Intelligence Feed to S3

```powershell
aws --endpoint-url http://localhost:4566 s3 cp path/to/threat-feed.json s3://threat-intelligence-bucket/threat-feeds/threat-feed.json
```

---

## Trigger Threat Feed Processing

Example API request:

```http
POST /threat-feeds/trigger
```

Request body:

```json
{
  "s3Key": "threat-feeds/threat-feed.json"
}
```

---

## Send a Simulated Threat Intelligence Event to SQS

```powershell
aws --endpoint-url http://localhost:4566 sqs send-message \
  --queue-url http://localhost:4566/000000000000/threat-intelligence-ingestion \
  --message-body '{
    "provider": "CrowdStrike",
    "generatedAt": "2026-05-08T10:00:00Z",
    "indicators": [
      {
        "indicatorType": "IP",
        "indicatorValue": "185.22.33.11",
        "severity": "HIGH",
        "confidenceScore": 91
      }
    ]
  }'
```

---

# Dead Letter Queue Handling

The ingestion queue is configured with a Dead Letter Queue (DLQ).

Messages that fail processing multiple times are automatically routed to:

```text
threat-intelligence-dlq
```

This simulates resilient message processing and failure isolation patterns commonly used in distributed systems.

---

# Downstream Event Distribution

After successful processing, the platform publishes domain events to:

```text
threat-intelligence-events
```

The SNS topic distributes events to downstream consumer queues:

- `threat-alerts`
- `threat-analytics`

This demonstrates asynchronous fanout architecture and loose coupling between services.

---

# Stopping the Environment

To shut down the environment:

```bash
docker compose down
```

---

# Platform Capabilities

The platform demonstrates:

- Event-driven architecture
- Asynchronous processing
- Distributed messaging patterns
- SNS fanout communication
- Dead Letter Queue handling
- Retry-oriented processing
- Threat intelligence ingestion workflows
- Cloud-native local development with LocalStack

---

# Additional Notes

The project is intentionally designed around distributed systems concepts such as:

- Decoupled services
- Eventual consistency
- Resilient ingestion pipelines
- Failure isolation
- Scalable downstream event distribution

These patterns are commonly used in modern cloud-native backend platforms.