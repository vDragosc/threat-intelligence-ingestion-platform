package com.threatintelligence;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.net.URI;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
		"spring.cloud.aws.credentials.access-key=test",
		"spring.cloud.aws.credentials.secret-key=test",
		"spring.cloud.aws.region.static=us-east-1"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ThreatIntelligenceIngestionApplicationTests {

	private static final Logger log = LoggerFactory.getLogger(ThreatIntelligenceIngestionApplicationTests.class);

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Value("${spring.cloud.aws.endpoint}")
	private String endpoint;

	@Value("${spring.cloud.aws.region.static}")
	private String region;

	@Value("${aws.s3.bucket}")
	private String bucket;

	@Value("${aws.sqs.input-queue}")
	private String inputQueueName;

	private S3Client s3Client;
	private SqsClient sqsClient;

	@BeforeAll
	void setup() {
		s3Client = S3Client.builder()
				.endpointOverride(URI.create(endpoint))
				.region(Region.of(region))
				.credentialsProvider(
						StaticCredentialsProvider.create(
								AwsBasicCredentials.create("test", "test")
						)
				)
				.serviceConfiguration(
						S3Configuration.builder()
								.pathStyleAccessEnabled(true)
								.build()
				)
				.build();

		sqsClient = SqsClient.builder()
				.endpointOverride(URI.create(endpoint))
				.region(Region.of(region))
				.credentialsProvider(
						StaticCredentialsProvider.create(
								AwsBasicCredentials.create("test", "test")
						)
				)
				.build();
	}

	private String queueUrl(String name) {
		return endpoint + "/000000000000/" + name;
	}

	@Test
	void contextLoads() {
		log.info("Application context loaded successfully at {}", LocalDateTime.now());
	}

	@Test
	void shouldProcessThreatFeedAndPublishDownstreamEvent() throws Exception {
		String key = "threat-feeds/test-feed.json";

		String json = """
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
        """;

		s3Client.putObject(
				PutObjectRequest.builder()
						.bucket(bucket)
						.key(key)
						.build(),
				RequestBody.fromString(json)
		);

		sqsClient.sendMessage(SendMessageRequest.builder()
				.queueUrl(queueUrl(inputQueueName))
				.messageBody("{\"s3Key\":\"" + key + "\"}")
				.build());

		Thread.sleep(3000);

		Integer providers = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM threat_provider WHERE provider_code = 'CROWDSTRIKE'",
				Integer.class
		);

		assertEquals(1, providers);

		Integer indicators = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM threat_indicator",
				Integer.class
		);

		assertTrue(indicators > 0);

		var response = sqsClient.receiveMessage(
				ReceiveMessageRequest.builder()
						.queueUrl(queueUrl("threat-alerts"))
						.maxNumberOfMessages(1)
						.waitTimeSeconds(2)
						.build()
		);

		assertFalse(response.messages().isEmpty());

		String body = response.messages().get(0).body();

		assertTrue(body.contains("CROWDSTRIKE"));
		assertTrue(body.contains("COMMERCIAL_FEED"));
	}
}