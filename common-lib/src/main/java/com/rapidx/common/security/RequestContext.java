package com.rapidx.common.security;

/**
 * Thread-local context to store request-scoped data like user info
 * Useful for passing authentication context across layers
 */
public class RequestContext {

    private static final ThreadLocal<String> currentUser = new ThreadLocal<>();
    private static final ThreadLocal<String> correlationId = new ThreadLocal<>();

    private RequestContext() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Set current authenticated user
     */
    public static void setCurrentUser(String username) {
        currentUser.set(username);
    }

    /**
     * Get current authenticated user
     */
    public static String getCurrentUser() {
        return currentUser.get();
    }

    /**
     * Set correlation ID for request tracking
     */
    public static void setCorrelationId(String id) {
        correlationId.set(id);
    }

    /**
     * Get correlation ID for request tracking
     */
    public static String getCorrelationId() {
        return correlationId.get();
    }

    /**
     * Clear all context data
     */
    public static void clear() {
        currentUser.remove();
        correlationId.remove();
    }
}
