package com.soa.workflow.service;

import com.soa.workflow.client.DownstreamHealthCheck;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks health of all services.
 */
@Service
public class SystemHealthService {

    private final List<DownstreamHealthCheck> downstreamHealthChecks;

    public SystemHealthService(List<DownstreamHealthCheck> downstreamHealthChecks) {
        this.downstreamHealthChecks = downstreamHealthChecks;
    }

    /**
     * Returns health status map for all services.
     */
    public Map<String, Object> checkAllServices() {
        Map<String, Object> statuses = new LinkedHashMap<>();
        for (DownstreamHealthCheck check : downstreamHealthChecks) {
            statuses.put(check.getServiceKey(), check.isHealthy() ? "UP" : "DOWN");
        }
        statuses.put("workflow_orchestrator_8084", "UP");
        return statuses;
    }
}
