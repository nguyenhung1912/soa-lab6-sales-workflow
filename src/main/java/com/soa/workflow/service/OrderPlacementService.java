package com.soa.workflow.service;

import com.soa.workflow.client.OrderServiceClient;
import com.soa.workflow.client.ProductServiceClient;
import com.soa.workflow.dto.ApiTraceEntry;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.PlaceOrderWorkflowRequest;
import com.soa.workflow.dto.ProductDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Single-responsibility service for Step 2: validating stock, creating order + order_items,
 * deducting inventory, and executing SOA Saga compensation rollback on failure (SRP).
 */
@Service
public class OrderPlacementService {

    private final ProductServiceClient productServiceClient;
    private final OrderServiceClient orderServiceClient;

    public OrderPlacementService(ProductServiceClient productServiceClient, OrderServiceClient orderServiceClient) {
        this.productServiceClient = productServiceClient;
        this.orderServiceClient = orderServiceClient;
    }

    public WorkflowExecutionResult placeOrderAndDeductStock(PlaceOrderWorkflowRequest request) {
        validateRequest(request);

        WorkflowExecutionResult result = new WorkflowExecutionResult();
        result.setWorkflowMode("STEP_2_PLACE_ORDER");
        List<ApiTraceEntry> traces = result.getApiTraces();

        Map<Integer, Integer> requestedQtyByProduct = aggregateRequestedQuantities(request.getItems());
        Map<Integer, ProductDto> productSnapshots = verifyInventory(requestedQtyByProduct, traces);

        OrderDto createdHeader = orderServiceClient.createOrderHeader(
                request.getCustomerName().trim(),
                request.getCustomerEmail().trim());
        Integer orderId = createdHeader.getId();
        traces.add(new ApiTraceEntry("Step 2.1", "Order Service (8082)", "POST",
                "/orders", "201 CREATED",
                "Tạo đơn hàng ID = " + orderId + " cho khách hàng " + request.getCustomerName().trim()));

        List<ProductDto> deductedSnapshots = new ArrayList<>();
        try {
            attachOrderItems(orderId, request.getItems(), productSnapshots, traces);
            List<ProductDto> updatedProducts = deductInventory(
                    requestedQtyByProduct, productSnapshots, deductedSnapshots, traces);

            result.setOrder(orderServiceClient.getOrderById(orderId));
            result.setUpdatedProducts(updatedProducts);
            return result;
        } catch (RuntimeException ex) {
            compensate(orderId, deductedSnapshots);
            throw ex;
        }
    }

    private void validateRequest(PlaceOrderWorkflowRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Dữ liệu đặt hàng không được để trống");
        }
        if (isBlank(request.getCustomerName())) {
            throw new IllegalArgumentException("Tên khách hàng (customer_name) không được để trống");
        }
        if (isBlank(request.getCustomerEmail())) {
            throw new IllegalArgumentException("Email khách hàng (customer_email) không được để trống");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Danh sách sản phẩm đặt mua (items) không được rỗng");
        }
        for (PlaceOrderWorkflowRequest.OrderLineInput item : request.getItems()) {
            if (item.getProductId() == null) {
                throw new IllegalArgumentException("Mỗi sản phẩm phải có product_id");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                        "Số lượng đặt mua cho sản phẩm ID=" + item.getProductId() + " phải lớn hơn 0");
            }
        }
    }

    private Map<Integer, Integer> aggregateRequestedQuantities(List<PlaceOrderWorkflowRequest.OrderLineInput> items) {
        Map<Integer, Integer> qtyMap = new LinkedHashMap<>();
        for (PlaceOrderWorkflowRequest.OrderLineInput line : items) {
            qtyMap.merge(line.getProductId(), line.getQuantity(), Integer::sum);
        }
        return qtyMap;
    }

    private Map<Integer, ProductDto> verifyInventory(Map<Integer, Integer> requestedQtyByProduct,
            List<ApiTraceEntry> traces) {
        Map<Integer, ProductDto> snapshots = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : requestedQtyByProduct.entrySet()) {
            Integer productId = entry.getKey();
            int requiredQty = entry.getValue();

            ProductDto product = productServiceClient.getProductById(productId);
            traces.add(new ApiTraceEntry("Step 1", "Product Service (8081)", "GET",
                    "/products/" + productId, "200 OK",
                    "Kiểm tra sản phẩm '" + product.getName() + "', tồn kho hiện tại = " + product.getQuantity()));

            int available = product.getQuantity() != null ? product.getQuantity() : 0;
            if (available < requiredQty) {
                throw new IllegalArgumentException(
                        "Sản phẩm '" + product.getName() + "' (ID=" + productId + ") không đủ tồn kho. Hiện còn "
                                + available + ", yêu cầu đặt " + requiredQty);
            }
            snapshots.put(productId, product);
        }
        return snapshots;
    }

    private void attachOrderItems(Integer orderId,
            List<PlaceOrderWorkflowRequest.OrderLineInput> items,
            Map<Integer, ProductDto> productSnapshots,
            List<ApiTraceEntry> traces) {
        for (PlaceOrderWorkflowRequest.OrderLineInput line : items) {
            ProductDto product = productSnapshots.get(line.getProductId());
            BigDecimal unitPrice = (line.getUnitPrice() != null && line.getUnitPrice().compareTo(BigDecimal.ZERO) >= 0)
                    ? line.getUnitPrice()
                    : product.getPrice();

            orderServiceClient.createOrderItem(
                    orderId,
                    product.getId(),
                    product.getName(),
                    line.getQuantity(),
                    unitPrice);
            traces.add(new ApiTraceEntry("Step 2.2", "Order Service (8082)", "POST",
                    "/order_items", "201 CREATED",
                    "Thêm SP #" + product.getId() + " (" + product.getName() + ") x" + line.getQuantity()
                            + " @ " + unitPrice));
        }
    }

    private List<ProductDto> deductInventory(Map<Integer, Integer> requestedQtyByProduct,
            Map<Integer, ProductDto> productSnapshots,
            List<ProductDto> deductedSnapshots,
            List<ApiTraceEntry> traces) {
        List<ProductDto> updatedProducts = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : requestedQtyByProduct.entrySet()) {
            Integer productId = entry.getKey();
            int orderedQty = entry.getValue();
            ProductDto snapshot = productSnapshots.get(productId);
            int remainingQty = snapshot.getQuantity() - orderedQty;

            ProductDto updated = productServiceClient.updateProductQuantity(snapshot, remainingQty);
            deductedSnapshots.add(snapshot);
            updatedProducts.add(updated);

            traces.add(new ApiTraceEntry("Step 2.3", "Product Service (8081)", "PUT",
                    "/products/" + productId, "200 OK",
                    "Cập nhật tồn kho SP #" + productId + ": " + snapshot.getQuantity() + " -> " + remainingQty));
        }
        return updatedProducts;
    }

    private void compensate(Integer orderId, List<ProductDto> deductedSnapshots) {
        for (ProductDto snapshot : deductedSnapshots) {
            try {
                productServiceClient.updateProductQuantity(snapshot, snapshot.getQuantity());
            } catch (Exception ignored) {
                // Best-effort stock restoration
            }
        }
        orderServiceClient.deleteOrderForRollback(orderId);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
