#!/bin/bash
set -e

echo "Initializing Threat Intelligence Platform infrastructure..."

# =========================================================
# S3 BUCKET
# =========================================================

echo "Creating S3 bucket: threat-intelligence-bucket"

awslocal s3 mb s3://threat-intelligence-bucket

# =========================================================
# SNS TOPIC
# =========================================================

echo "Creating SNS topic: threat-intelligence-events"

TOPIC_ARN=$(awslocal sns create-topic \
  --name threat-intelligence-events \
  --query 'TopicArn' \
  --output text)

# =========================================================
# DEAD LETTER QUEUE
# =========================================================

echo "Creating Dead Letter Queue: threat-intelligence-dlq"

DLQ_URL=$(awslocal sqs create-queue \
  --queue-name threat-intelligence-dlq \
  --query 'QueueUrl' \
  --output text)

DLQ_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url "$DLQ_URL" \
  --attribute-name QueueArn \
  --query 'Attributes.QueueArn' \
  --output text)

# =========================================================
# MAIN INGESTION QUEUE
# =========================================================

echo "Creating ingestion queue: threat-intelligence-ingestion"

INGESTION_QUEUE_URL=$(awslocal sqs create-queue \
  --queue-name threat-intelligence-ingestion \
  --attributes RedrivePolicy="{\"deadLetterTargetArn\":\"$DLQ_ARN\",\"maxReceiveCount\":\"3\"}" \
  --query 'QueueUrl' \
  --output text)

INGESTION_QUEUE_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url "$INGESTION_QUEUE_URL" \
  --attribute-name QueueArn \
  --query 'Attributes.QueueArn' \
  --output text)

# =========================================================
# ALERTS QUEUE
# =========================================================

echo "Creating downstream alerts queue: threat-alerts"

ALERTS_QUEUE_URL=$(awslocal sqs create-queue \
  --queue-name threat-alerts \
  --query 'QueueUrl' \
  --output text)

ALERTS_QUEUE_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url "$ALERTS_QUEUE_URL" \
  --attribute-name QueueArn \
  --query 'Attributes.QueueArn' \
  --output text)

# =========================================================
# ANALYTICS QUEUE
# =========================================================

echo "Creating downstream analytics queue: threat-analytics"

ANALYTICS_QUEUE_URL=$(awslocal sqs create-queue \
  --queue-name threat-analytics \
  --query 'QueueUrl' \
  --output text)

ANALYTICS_QUEUE_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url "$ANALYTICS_QUEUE_URL" \
  --attribute-name QueueArn \
  --query 'Attributes.QueueArn' \
  --output text)

# =========================================================
# SNS SUBSCRIPTIONS
# =========================================================

echo "Subscribing downstream queues to SNS topic"

awslocal sns subscribe \
  --topic-arn "$TOPIC_ARN" \
  --protocol sqs \
  --notification-endpoint "$ALERTS_QUEUE_ARN"

awslocal sns subscribe \
  --topic-arn "$TOPIC_ARN" \
  --protocol sqs \
  --notification-endpoint "$ANALYTICS_QUEUE_ARN"

# =========================================================
# SQS ACCESS POLICIES
# =========================================================

echo "Configuring SQS access policies for SNS publishing"

create_queue_policy () {
  QUEUE_URL=$1
  QUEUE_ARN=$2

  POLICY=$(cat <<EOF
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": "*",
      "Action": "sqs:SendMessage",
      "Resource": "$QUEUE_ARN",
      "Condition": {
        "ArnEquals": {
          "aws:SourceArn": "$TOPIC_ARN"
        }
      }
    }
  ]
}
EOF
)

  ESCAPED_POLICY=$(echo $POLICY | sed 's/"/\\"/g')

  awslocal sqs set-queue-attributes \
    --queue-url "$QUEUE_URL" \
    --attributes "{\"Policy\": \"$ESCAPED_POLICY\"}"
}

create_queue_policy "$ALERTS_QUEUE_URL" "$ALERTS_QUEUE_ARN"
create_queue_policy "$ANALYTICS_QUEUE_URL" "$ANALYTICS_QUEUE_ARN"

echo "Threat Intelligence Platform infrastructure initialized successfully."