package com.rapidx.aggregator.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * WebClient configuration for making async REST calls
 * Demonstrates non-blocking HTTP client for microservice communication
 */
@Configuration
public class WebClientConfig {

    /**
     * WebClient bean for auth-service
     */
    @Bean(name = "authServiceWebClient")
    public WebClient authServiceWebClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8081")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * WebClient bean for account-service
     */
    @Bean(name = "accountServiceWebClient")
    public WebClient accountServiceWebClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8080")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * WebClient bean for audit-service
     */
    @Bean(name = "auditServiceWebClient")
    public WebClient auditServiceWebClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8084")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * WebClient bean for history-service
     */
    @Bean(name = "historyServiceWebClient")
    public WebClient historyServiceWebClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8085")
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * General purpose WebClient bean
     */
    @Bean(name = "generalWebClient")
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
