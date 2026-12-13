package com.soa.workflow.service;

import com.soa.workflow.client.OrderServiceClient;
import com.soa.workflow.dto.ApiTraceEntry;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import com.soa.workflow.dto.WorkflowStepRequests;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Single-responsibility service for Step 3: simulating third-party payment & shipping
 * and updating the order status via Order Service (SRP).
 */
@Service
public class FulfillmentService {

    private static final DateTimeFormatter CODE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final OrderServiceClient orderServiceClient;

    public FulfillmentService(OrderServiceClient orderServiceClient) {
        this.orderServiceClient = orderServiceClient;
    }

    public WorkflowExecutionResult completeOrderFulfillment(Integer orderId,
            WorkflowStepRequests.CompleteOrderRequest request) {
        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException("ID đơn hàng không hợp lệ");
        }

        String targetStatus = (request != null && !isBlank(request.getStatus()))
                ? request.getStatus().trim().toLowerCase()
                : "completed";
        String paymentMethod = (request != null && !isBlank(request.getPaymentMethod()))
                ? request.getPaymentMethod().trim()
                : "VNPAY";
        String shippingProvider = (request != null && !isBlank(request.getShippingProvider()))
                ? request.getShippingProvider().trim()
                : "GHN Express";

        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String timeTag = LocalDateTime.now().format(CODE_TIME_FORMAT);
        WorkflowExecutionResult.ThirdPartyFulfillmentInfo fulfillment =
                new WorkflowExecutionResult.ThirdPartyFulfillmentInfo(
                        paymentMethod,
                        "PAY-" + timeTag + "-" + suffix,
                        "PAID",
                        shippingProvider,
                        "SHIP-" + timeTag + "-" + suffix,
                        "DELIVERED");

        WorkflowExecutionResult result = new WorkflowExecutionResult();
        result.setWorkflowMode("STEP_3_FULFILLMENT");
        result.setFulfillment(fulfillment);
        result.getApiTraces().add(new ApiTraceEntry("Step 3.1", "Third-Party Payment & Shipping (Simulated)", "EXEC",
                "payment=" + paymentMethod + ", shipping=" + shippingProvider, "OK",
                "Thanh toán " + fulfillment.getPaymentTransactionId() + " & Giao hàng "
                        + fulfillment.getTrackingCode() + " hoàn tất"));

        OrderDto updatedOrder = orderServiceClient.updateOrderStatus(orderId, targetStatus);
        result.setOrder(updatedOrder);
        result.getApiTraces().add(new ApiTraceEntry("Step 3.2", "Order Service (8082)", "PUT",
                "/orders/" + orderId, "200 OK",
                "Cập nhật trạng thái đơn hàng #" + orderId + " -> '" + updatedOrder.getStatus() + "'"));

        return result;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
