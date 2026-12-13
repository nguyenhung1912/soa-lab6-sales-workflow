package com.soa.workflow.client;

/**
 * Contract for checking downstream SOA service availability (ISP & OCP).
 */
public interface DownstreamHealthCheck {

    /**
     * Unique key used in the health response payload (e.g. "product_service_8081").
     */
    String getServiceKey();

    /**
     * Returns true when the downstream service responds.
     */
    boolean isHealthy();
}
