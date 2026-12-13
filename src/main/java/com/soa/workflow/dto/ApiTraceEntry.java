package com.soa.workflow.dto;

import java.time.LocalDateTime;

/**
 * Trace record of each REST API call executed across SOA services during a workflow.
 */
public class ApiTraceEntry {

    private String step;
    private String service;
    private String method;
    private String endpoint;
    private String status;
    private String detail;
    private LocalDateTime timestamp = LocalDateTime.now();

    public ApiTraceEntry() {
    }

    public ApiTraceEntry(String step, String service, String method, String endpoint, String status, String detail) {
        this.step = step;
        this.service = service;
        this.method = method;
        this.endpoint = endpoint;
        this.status = status;
        this.detail = detail;
        this.timestamp = LocalDateTime.now();
    }

    public String getStep() {
        return step;
    }

    public void setStep(String step) {
        this.step = step;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
