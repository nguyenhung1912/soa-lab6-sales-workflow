package com.soa.workflow.client;

import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.ProductReportDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST client communicating with Reporting Service (Lab 5 - Port 8083).
 */
@Service
public class ReportingServiceClient extends BaseServiceClient {

    public ReportingServiceClient(RestClient restClient,
            @Value("${reporting.service.base-url:http://localhost:8083}") String reportingBaseUrl) {
        super(restClient, reportingBaseUrl, "Reporting Service", "reporting_service_8083");
    }

    public OrderReportDto createOrderReport(Integer orderId, BigDecimal costRatio, Map<Integer, BigDecimal> itemCosts) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("order_id", orderId);
        if (costRatio != null) {
            payload.put("cost_ratio", costRatio);
        }
        if (itemCosts != null && !itemCosts.isEmpty()) {
            payload.put("item_costs", itemCosts);
        }
        payload.put("include_pending", false);

        return execute("tạo báo cáo đơn hàng ID = " + orderId, () -> {
            OrderReportDto report = restClient.post()
                    .uri(baseUrl + "/reports/orders")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(OrderReportDto.class);
            return requireNonNull(report, 502, "Reporting Service trả về rỗng khi tạo báo cáo đơn hàng");
        });
    }

    public ProductReportDto createProductReport(Integer productId, BigDecimal unitCost, BigDecimal costRatio) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("product_id", productId);
        if (unitCost != null) {
            payload.put("unit_cost", unitCost);
        }
        if (costRatio != null) {
            payload.put("cost_ratio", costRatio);
        }
        payload.put("include_pending", false);

        return execute("tạo báo cáo sản phẩm ID = " + productId, () -> {
            ProductReportDto report = restClient.post()
                    .uri(baseUrl + "/reports/products")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(ProductReportDto.class);
            return requireNonNull(report, 502, "Reporting Service trả về rỗng khi tạo báo cáo sản phẩm");
        });
    }

    public List<OrderReportDto> getAllOrderReports() {
        return execute("lấy danh sách báo cáo đơn hàng", () -> {
            List<OrderReportDto> reports = restClient.get()
                    .uri(baseUrl + "/reports/orders")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<OrderReportDto>>() {});
            return reports != null ? reports : List.of();
        });
    }

    public OrderReportDto getOrderReportById(Integer id) {
        return execute("truy vấn báo cáo đơn hàng ID = " + id, () -> {
            OrderReportDto report = restClient.get()
                    .uri(baseUrl + "/reports/orders/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(OrderReportDto.class);
            return requireNonNull(report, 404, "Không tìm thấy báo cáo đơn hàng với ID = " + id);
        });
    }

    public List<ProductReportDto> getAllProductReports(Integer productId) {
        String uri = (productId != null)
                ? baseUrl + "/reports/products?productId=" + productId
                : baseUrl + "/reports/products";
        return execute("lấy danh sách báo cáo sản phẩm", () -> {
            List<ProductReportDto> reports = restClient.get()
                    .uri(uri)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ProductReportDto>>() {});
            return reports != null ? reports : List.of();
        });
    }

    public ProductReportDto getProductReportById(Integer id) {
        return execute("truy vấn báo cáo sản phẩm ID = " + id, () -> {
            ProductReportDto report = restClient.get()
                    .uri(baseUrl + "/reports/products/{id}", id)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(ProductReportDto.class);
            return requireNonNull(report, 404, "Không tìm thấy báo cáo sản phẩm với ID = " + id);
        });
    }
}
