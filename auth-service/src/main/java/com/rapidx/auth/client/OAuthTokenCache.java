package com.rapidx.auth.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;

/**
 * OAuth Token Cache component for auth-service.
 * Pattern: Token caching with automatic refresh and expiry management.
 */
@Component
public class OAuthTokenCache {

    private static final Logger LOGGER = LoggerFactory.getLogger(OAuthTokenCache.class);

    @Value("${oauth.token.url:http://localhost:8080/oauth/token}")
    private String oauthTokenUrl;

    @Value("${oauth.client.id:auth-service-client}")
    private String clientId;

    @Value("${oauth.client.secret:auth-secret}")
    private String clientSecret;

    @Value("${oauth.token.refresh.buffer:300}")
    private int tokenRefreshBufferSeconds;

    private String cachedToken;
    private Instant tokenExpiryTime;

    private final WebClient webClient;

    public OAuthTokenCache(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Get OAuth Access Token with automatic refresh.
     * Pattern: Lazy loading with cache invalidation check.
     *
     * @return Bearer token string for Authorization header
     */
    public String getOAuthAccessToken() {
        if (cachedToken == null || isTokenExpired()) {
            LOGGER.info("OAuth token is null or expired. Fetching new token from: {}", oauthTokenUrl);
            refreshToken();
        }
        return "Bearer " + cachedToken;
    }

    /**
     * Check if the cached token is expired or about to expire.
     * Pattern: Buffer time to refresh token before actual expiry.
     *
     * @return true if token should be refreshed
     */
    private boolean isTokenExpired() {
        if (tokenExpiryTime == null) {
            return true;
        }
        // Refresh token if it expires within the buffer time
        return Instant.now().plusSeconds(tokenRefreshBufferSeconds).isAfter(tokenExpiryTime);
    }

    /**
     * Refresh the OAuth token by calling the token endpoint.
     * Pattern: Synchronous WebClient call with error handling and fallback.
     */
    private void refreshToken() {
        try {
            LOGGER.info("Refreshing OAuth token from endpoint: {}", oauthTokenUrl);

            String requestBody = String.format(
                    "grant_type=client_credentials&client_id=%s&client_secret=%s",
                    clientId,
                    clientSecret
            );

            TokenResponse response = webClient.post()
                    .uri(oauthTokenUrl)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(TokenResponse.class)
                    .block();

            if (response != null && response.getAccessToken() != null) {
                this.cachedToken = response.getAccessToken();
                int expiresIn = response.getExpiresIn() != null ? response.getExpiresIn() : 3600;
                this.tokenExpiryTime = Instant.now().plusSeconds(expiresIn);
                LOGGER.info("OAuth token refreshed successfully. Expires in: {} seconds", expiresIn);
            } else {
                LOGGER.error("Failed to refresh OAuth token: null response");
                useFallbackToken();
            }
        } catch (Exception e) {
            LOGGER.error("Error refreshing OAuth token: {}", e.getMessage(), e);
            useFallbackToken();
        }
    }

    /**
     * Use a fallback token for development/testing.
     * Pattern: Graceful degradation when external service is unavailable.
     */
    private void useFallbackToken() {
        LOGGER.warn("Using fallback token for development");
        this.cachedToken = "fallback-dev-token";
        this.tokenExpiryTime = Instant.now().plusSeconds(3600);
    }

    /**
     * Manually invalidate the cached token.
     * Pattern: Force refresh on next token request.
     */
    public void invalidateToken() {
        LOGGER.info("Invalidating cached OAuth token");
        this.cachedToken = null;
        this.tokenExpiryTime = null;
    }

    /**
     * Get current token expiry time.
     *
     * @return Instant when token expires, or null if no token cached
     */
    public Instant getTokenExpiryTime() {
        return tokenExpiryTime;
    }

    /**
     * DTO for OAuth token response.
     * Pattern: Inner class for response mapping.
     */
    private static class TokenResponse {
        private String access_token;
        private String token_type;
        private Integer expires_in;
        private String scope;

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

        public String getScope() {
            return scope;
        }

        public void setScope(String scope) {
            this.scope = scope;
        }
    }
}
