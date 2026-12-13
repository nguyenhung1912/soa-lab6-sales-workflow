package com.soa.workflow.client;

import com.soa.workflow.config.SecurityTokenContext;
import com.soa.workflow.exception.DownstreamServiceException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

import java.util.function.Supplier;

/**
 * Shared base client eliminating duplicated JWT header construction, health probing,
 * and downstream error handling across all SOA REST clients (DRY).
 */
public abstract class BaseServiceClient implements DownstreamHealthCheck {

    protected final RestClient restClient;
    protected final String baseUrl;
    private final String serviceName;
    private final String serviceKey;

    protected BaseServiceClient(RestClient restClient, String baseUrl, String serviceName, String serviceKey) {
        this.restClient = restClient;
        this.baseUrl = baseUrl;
        this.serviceName = serviceName;
        this.serviceKey = serviceKey;
    }

    @Override
    public String getServiceKey() {
        return serviceKey;
    }

    @Override
    public boolean isHealthy() {
        try {
            restClient.get().uri(baseUrl + "/v3/api-docs").retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException ignored) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    protected String requireBearerHeader() {
        String header = SecurityTokenContext.toBearerHeader(SecurityTokenContext.getToken());
        if (header == null) {
            throw new DownstreamServiceException(401, "Thiếu JWT Token để gọi " + serviceName);
        }
        return header;
    }

    protected <T> T execute(String actionDescription, Supplier<T> call) {
        try {
            return call.get();
        } catch (DownstreamServiceException e) {
            throw e;
        } catch (HttpStatusCodeException e) {
            throw new DownstreamServiceException(
                    e.getStatusCode().value(),
                    serviceName + " lỗi khi " + actionDescription + ": " + e.getResponseBodyAsString(),
                    e);
        } catch (Exception e) {
            throw new DownstreamServiceException(
                    503,
                    "Không thể kết nối tới " + serviceName + " (" + baseUrl + ") khi " + actionDescription + ".",
                    e);
        }
    }

    protected <T> T requireNonNull(T body, int statusIfNull, String message) {
        if (body == null) {
            throw new DownstreamServiceException(statusIfNull, message);
        }
        return body;
    }
}
