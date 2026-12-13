package com.soa.workflow.client;

/**
 * Checks downstream service health.
 */
public interface DownstreamHealthCheck {

    /**
     * Gets service key.
     */
    String getServiceKey();

    /**
     * Checks if service is up.
     */
    boolean isHealthy();
}
