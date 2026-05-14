# How to Run and Test the Threat Intelligence Ingestion Platform

## 1. Start the Local Infrastructure

From the project root, run:

```powershell
docker compose up --build
```

This starts:

- PostgreSQL
- LocalStack
- S3
- SQS
- SNS

The initialization script creates:

```text
S3:
- threat-intelligence-bucket

SQS:
- threat-intelligence-ingestion
- threat-intelligence-dlq
- threat-alerts
- threat-analytics

SNS:
- threat-intelligence-events
```

---

## 2. Run the Application

Before starting the application from IntelliJ, configure the following environment variables:

```text
AWS_ACCESS_KEY_ID=test
AWS_SECRET_ACCESS_KEY=test
AWS_REGION=us-east-1
AWS_ENDPOINT=http://localhost:4566
```

Then run:

```text
ThreatIntelligenceIngestionApplication
```

---

## 3. Upload a Sample Threat Feed to S3

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 s3 cp sample-data/threat-feed-1.json s3://threat-intelligence-bucket/threat-feeds/threat-feed-1.json
```

---

## 4. Send an Ingestion Message to SQS

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs send-message --queue-url http://localhost:4566/000000000000/threat-intelligence-ingestion --message-body file://sample-data/messages/message.json
```

The message should contain:

```json
{
  "s3Key": "threat-feeds/threat-feed-1.json"
}
```

---

## 5. Verify Database Persistence

Connect to PostgreSQL using:

```text
host: localhost
port: 6432
database: threatdb
user: threatuser
password: threatpass
```

Run:

```sql
SELECT * FROM threat_provider;
SELECT * FROM threat_indicator;
```

You should see the ingested provider and threat indicators.

---

## 6. Verify SNS Fanout

After successful processing, the application publishes a domain event to SNS.

SNS distributes the event to:

```text
threat-alerts
threat-analytics
```

Check the alerts queue:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs receive-message --queue-url http://localhost:4566/000000000000/threat-alerts --max-number-of-messages 10
```

Check the analytics queue:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs receive-message --queue-url http://localhost:4566/000000000000/threat-analytics --max-number-of-messages 10
```

---

## 7. Verify DLQ Behavior

The main ingestion queue is configured with a Dead Letter Queue:

```text
threat-intelligence-dlq
```

If processing fails repeatedly, SQS will move the message to the DLQ automatically after the configured max receive count is exceeded.

Check the DLQ:

```powershell
aws --endpoint-url=http://localhost:4566 --region us-east-1 sqs receive-message --queue-url http://localhost:4566/000000000000/threat-intelligence-dlq --max-number-of-messages 10
```

---

## 8. Run Tests

```powershell
./gradlew test
```

---

## Notes

The platform uses LocalStack to simulate AWS services locally.

The ingestion flow is:

```text
SQS message
    -> S3 file download
    -> JSON parsing
    -> PostgreSQL persistence
    -> SNS event publishing
    -> downstream SQS fanout
```