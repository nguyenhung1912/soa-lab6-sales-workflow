package com.soa.workflow.config;

/**
 * Thread-local holder for the current request's JWT token so it can be forwarded
 * to downstream SOA services (Product, Order, Reporting).
 */
public final class SecurityTokenContext {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final ThreadLocal<String> TOKEN_HOLDER = new ThreadLocal<>();

    private SecurityTokenContext() {
    }

    public static void setToken(String token) {
        TOKEN_HOLDER.set(stripBearerPrefix(token));
    }

    public static String getToken() {
        return TOKEN_HOLDER.get();
    }

    public static String toBearerHeader(String rawOrBearerToken) {
        if (rawOrBearerToken == null || rawOrBearerToken.trim().isEmpty()) {
            return null;
        }
        String trimmed = rawOrBearerToken.trim();
        return trimmed.startsWith(BEARER_PREFIX) ? trimmed : BEARER_PREFIX + trimmed;
    }

    public static String stripBearerPrefix(String rawOrBearerToken) {
        if (rawOrBearerToken == null) {
            return null;
        }
        String trimmed = rawOrBearerToken.trim();
        return trimmed.startsWith(BEARER_PREFIX) ? trimmed.substring(BEARER_PREFIX.length()).trim() : trimmed;
    }

    public static void clear() {
        TOKEN_HOLDER.remove();
    }
}
