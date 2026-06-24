package com.rapidx.accoutservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;

/**
 * OAuth Token Cache component for managing access tokens.
 * This class demonstrates OAuth token caching pattern with automatic token refresh.
 */
@Component
public class OAuthTokenCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(OAuthTokenCache.class);

    @Value("${oauth.token.url:http://localhost:8080/oauth/token}")
    private String oauthTokenUrl;

    @Value("${oauth.client.id:default-client-id}")
    private String clientId;

    @Value("${oauth.client.secret:default-client-secret}")
    private String clientSecret;

    private String cachedToken;
    private Instant tokenExpiryTime;

    private final WebClient webClient;

    public OAuthTokenCache(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Get OAuth Access Token with automatic refresh if expired.
     * Pattern: Token caching with lazy loading and auto-refresh.
     *
     * @return Bearer token string
     */
    public String getOAuthAccessToken() {
        if (cachedToken == null || isTokenExpired()) {
            LOGGER.info("OAuth token is null or expired. Fetching new token from: {}", oauthTokenUrl);
            refreshToken();
        }
        return "Bearer " + cachedToken;
    }

    /**
     * Check if cached token is expired.
     *
     * @return true if token is expired or about to expire in next 5 minutes
     */
    private boolean isTokenExpired() {
        if (tokenExpiryTime == null) {
            return true;
        }
        // Consider token expired if it expires in next 5 minutes (buffer time)
        return Instant.now().plusSeconds(300).isAfter(tokenExpiryTime);
    }

    /**
     * Refresh OAuth token by calling the token endpoint.
     * Pattern: Synchronous token fetch using WebClient.
     */
    private void refreshToken() {
        try {
            LOGGER.info("Refreshing OAuth token from endpoint: {}", oauthTokenUrl);

            TokenResponse response = webClient.post()
                    .uri(oauthTokenUrl)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .bodyValue(String.format("grant_type=client_credentials&client_id=%s&client_secret=%s",
                            clientId, clientSecret))
                    .retrieve()
                    .bodyToMono(TokenResponse.class)
                    .block();

            if (response != null && response.getAccessToken() != null) {
                this.cachedToken = response.getAccessToken();
                // Set expiry time (default 3600 seconds if not provided)
                int expiresIn = response.getExpiresIn() != null ? response.getExpiresIn() : 3600;
                this.tokenExpiryTime = Instant.now().plusSeconds(expiresIn);
                LOGGER.info("OAuth token refreshed successfully. Expires in: {} seconds", expiresIn);
            } else {
                LOGGER.error("Failed to refresh OAuth token: null response or access token");
                this.cachedToken = "default-token";
                this.tokenExpiryTime = Instant.now().plusSeconds(3600);
            }
        } catch (Exception e) {
            LOGGER.error("Error refreshing OAuth token: {}", e.getMessage(), e);
            // Fallback to default token for development
            this.cachedToken = "default-token";
            this.tokenExpiryTime = Instant.now().plusSeconds(3600);
        }
    }

    /**
     * Invalidate the cached token, forcing a refresh on next request.
     */
    public void invalidateToken() {
        LOGGER.info("Invalidating cached OAuth token");
        this.cachedToken = null;
        this.tokenExpiryTime = null;
    }

    /**
     * DTO for OAuth token response.
     */
    private static class TokenResponse {
        private String access_token;
        private String token_type;
        private Integer expires_in;

        public String getAccessToken() {
            return access_token;
        }

        public void setAccessToken(String access_token) {
            this.access_token = access_token;
        }

        public String getTokenType() {
            return token_type;
        }

        public void setTokenType(String token_type) {
            this.token_type = token_type;
        }

        public Integer getExpiresIn() {
            return expires_in;
        }

        public void setExpiresIn(Integer expires_in) {
            this.expires_in = expires_in;
        }
    }
}
