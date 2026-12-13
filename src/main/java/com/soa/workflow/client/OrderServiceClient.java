package com.soa.workflow.client;

import com.soa.workflow.dto.OrderDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client for Order Service.
 */
@Service
public class OrderServiceClient extends BaseServiceClient {

    public OrderServiceClient(RestClient restClient,
            @Value("${order.service.base-url:http://localhost:8082}") String orderBaseUrl) {
        super(restClient, orderBaseUrl, "Order Service", "order_service_8082");
    }

    public List<OrderDto> getAllOrders() {
        return execute("lấy danh sách đơn hàng", () -> {
            List<OrderDto> orders = restClient.get()
                    .uri(baseUrl + "/orders")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<OrderDto>>() {});
            return orders != null ? orders : List.of();
        });
    }

    public OrderDto getOrderById(Integer orderId) {
        return execute("truy vấn đơn hàng ID = " + orderId, () -> {
            OrderDto order = restClient.get()
                    .uri(baseUrl + "/orders/{id}", orderId)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .body(OrderDto.class);
            return requireNonNull(order, 404, "Không tìm thấy đơn hàng với ID = " + orderId);
        });
    }

    /**
     * Creates a new order header.
     */
    public OrderDto createOrderHeader(String customerName, String customerEmail) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("customer_name", customerName);
        payload.put("customer_email", customerEmail);
        payload.put("status", "pending");
        payload.put("items", Collections.emptyList());

        return execute("tạo đơn hàng mới", () -> {
            OrderDto created = restClient.post()
                    .uri(baseUrl + "/orders")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(OrderDto.class);
            OrderDto valid = requireNonNull(created, 502, "Order Service trả về dữ liệu rỗng khi tạo đơn hàng");
            requireNonNull(valid.getId(), 502, "Order Service không trả về ID đơn hàng vừa tạo");
            return valid;
        });
    }

    /**
     * Adds an item to an order.
     */
    public OrderDto.OrderItemDto createOrderItem(Integer orderId, Integer productId, String productName,
            Integer quantity, BigDecimal unitPrice) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("order_id", orderId);
        payload.put("product_id", productId);
        payload.put("product_name", productName);
        payload.put("quantity", quantity);
        payload.put("unit_price", unitPrice);

        return execute("thêm sản phẩm ID = " + productId + " vào đơn hàng", () -> {
            OrderDto.OrderItemDto created = restClient.post()
                    .uri(baseUrl + "/order_items")
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(OrderDto.OrderItemDto.class);
            return requireNonNull(created, 502, "Order Service trả về rỗng khi thêm mặt hàng");
        });
    }

    /**
     * Updates order status.
     */
    public OrderDto updateOrderStatus(Integer orderId, String status) {
        return execute("cập nhật trạng thái đơn hàng ID = " + orderId, () -> {
            OrderDto updated = restClient.put()
                    .uri(baseUrl + "/orders/{id}", orderId)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("status", status))
                    .retrieve()
                    .body(OrderDto.class);
            return requireNonNull(updated, 502, "Order Service trả về rỗng khi cập nhật trạng thái đơn hàng");
        });
    }

    /**
     * Deletes an order during rollback.
     */
    public void deleteOrderForRollback(Integer orderId) {
        try {
            restClient.delete()
                    .uri(baseUrl + "/orders/{id}", orderId)
                    .header(HttpHeaders.AUTHORIZATION, requireBearerHeader())
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }
    }
}
