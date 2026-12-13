package com.soa.workflow.client;

import com.soa.workflow.config.SecurityTokenContext;
import com.soa.workflow.dto.AuthResponse;
import com.soa.workflow.dto.LoginRequest;
import com.soa.workflow.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Client for Auth Service.
 */
@Service
public class AuthServiceClient extends BaseServiceClient {

    public AuthServiceClient(RestClient restClient,
            @Value("${auth.service.base-url:http://localhost:8080}") String authBaseUrl) {
        super(restClient, authBaseUrl, "Auth Service", "auth_service_8080");
    }

    /**
     * Logs in and returns JWT response.
     */
    public AuthResponse login(LoginRequest request) {
        try {
            AuthResponse response = restClient.post()
                    .uri(baseUrl + "/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(AuthResponse.class);
            return requireNonNull(response, 502, "Phản hồi rỗng từ Auth Service");
        } catch (HttpClientErrorException.Unauthorized e) {
            AuthResponse errorBody = e.getResponseBodyAs(AuthResponse.class);
            String msg = (errorBody != null && errorBody.getMessage() != null)
                    ? errorBody.getMessage()
                    : "Sai tên đăng nhập hoặc mật khẩu";
            throw new DownstreamServiceException(401, msg, e);
        } catch (DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new DownstreamServiceException(503,
                    "Không thể kết nối tới Auth Service (" + baseUrl + "). Vui lòng đảm bảo Lab 2 đang chạy.", e);
        }
    }

    public AuthResponse validateToken(String authHeaderOrToken) {
        String headerValue = SecurityTokenContext.toBearerHeader(authHeaderOrToken);
        if (headerValue == null) {
            return new AuthResponse(false, "Thiếu token xác thực trong Header Authorization");
        }

        try {
            AuthResponse response = restClient.get()
                    .uri(baseUrl + "/auth")
                    .header(HttpHeaders.AUTHORIZATION, headerValue)
                    .retrieve()
                    .body(AuthResponse.class);
            return response != null ? response : new AuthResponse(false, "Phản hồi rỗng từ Auth Service");
        } catch (HttpClientErrorException.Unauthorized e) {
            AuthResponse errorBody = e.getResponseBodyAs(AuthResponse.class);
            if (errorBody != null && errorBody.getMessage() != null) {
                return errorBody;
            }
            return new AuthResponse(false, "Token không hợp lệ hoặc đã hết hạn");
        } catch (Exception e) {
            return new AuthResponse(false,
                    "Không thể kết nối tới Auth Service (" + baseUrl + "). Vui lòng đảm bảo Lab 2 đang chạy.");
        }
    }

    @Override
    public boolean isHealthy() {
        if (super.isHealthy()) {
            return true;
        }
        try {
            restClient.get().uri(baseUrl + "/auth").retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException ignored) {
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
