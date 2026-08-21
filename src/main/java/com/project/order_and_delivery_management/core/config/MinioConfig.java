package com.project.order_and_delivery_management.core.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class MinioConfig {

    private final MinioProperties minioProperties;

    @Bean("minioOperationClient")
    public MinioClient minioOperationClient() {
        return buildClient(minioProperties.getEndpoint());
    }

    @Bean("minioPresignClient")
    public MinioClient minioPresignClient() {
        return buildClient(minioProperties.getPublicEndpoint());
    }

    private MinioClient buildClient(String endpoint) {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(minioProperties.getAccessKey(), minioProperties.getSecretKey())
                .build();
    }
}