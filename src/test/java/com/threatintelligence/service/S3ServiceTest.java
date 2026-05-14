package com.threatintelligence.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Value;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.ByteArrayInputStream;
import java.io.IOException;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.any;

@ExtendWith(MockitoExtension.class)
class S3ServiceTest {

    @Mock
    private S3Client s3Client;

    @InjectMocks
    private S3Service s3Service;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Test
    void shouldDownloadFileFromS3() throws IOException {
        String key = "test.json";

        ResponseInputStream<GetObjectResponse> stream =
                new ResponseInputStream<>(GetObjectResponse.builder().build(),
                        new ByteArrayInputStream("content".getBytes()));

        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenReturn(stream);

        ResponseInputStream<GetObjectResponse> result =
                (ResponseInputStream<GetObjectResponse>) s3Service.downloadFile(bucketName, key);

        String content = new String(result.readAllBytes());

        assertEquals("content", content);
    }
}