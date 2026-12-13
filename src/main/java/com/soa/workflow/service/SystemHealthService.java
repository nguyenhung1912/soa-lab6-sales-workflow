package com.soa.workflow.service;

import com.soa.workflow.client.DownstreamHealthCheck;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Single-responsibility service aggregating health status of all registered SOA services (SRP & OCP).
 */
@Service
public class SystemHealthService {

    private final List<DownstreamHealthCheck> downstreamHealthChecks;

    public SystemHealthService(List<DownstreamHealthCheck> downstreamHealthChecks) {
        this.downstreamHealthChecks = downstreamHealthChecks;
    }

    public Map<String, Object> checkAllServices() {
        Map<String, Object> statuses = new LinkedHashMap<>();
        for (DownstreamHealthCheck check : downstreamHealthChecks) {
            statuses.put(check.getServiceKey(), check.isHealthy() ? "UP" : "DOWN");
        }
        statuses.put("workflow_orchestrator_8084", "UP");
        return statuses;
    }
}
