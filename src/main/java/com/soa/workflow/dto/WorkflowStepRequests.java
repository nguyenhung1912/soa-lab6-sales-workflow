package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Request payloads for Step 3 (Fulfillment) and Step 4 (Reporting).
 */
public final class WorkflowStepRequests {

    private WorkflowStepRequests() {
    }

    /**
     * Step 3: Payment & shipping completion -> PUT /orders/{id} status.
     */
    public static class CompleteOrderRequest {

        @Schema(description = "Trạng thái đơn hàng sau thanh toán & vận chuyển", example = "completed")
        private String status = "completed";

        @JsonProperty("payment_method")
        @JsonAlias("paymentMethod")
        @Schema(description = "Phương thức thanh toán bên thứ 3 (giả lập)", example = "VNPAY")
        private String paymentMethod = "VNPAY";

        @JsonProperty("shipping_provider")
        @JsonAlias("shippingProvider")
        @Schema(description = "Đơn vị vận chuyển bên thứ 3 (giả lập)", example = "GHN Express")
        private String shippingProvider = "GHN Express";

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public void setPaymentMethod(String paymentMethod) {
            this.paymentMethod = paymentMethod;
        }

        public String getShippingProvider() {
            return shippingProvider;
        }

        public void setShippingProvider(String shippingProvider) {
            this.shippingProvider = shippingProvider;
        }
    }

    /**
     * Step 4: Generate order report and product reports via Reporting Service (8083).
     */
    public static class GenerateReportsRequest {

        @JsonProperty("order_id")
        @JsonAlias("orderId")
        @Schema(description = "ID đơn hàng đã hoàn thành", example = "1")
        private Integer orderId;

        @JsonProperty("cost_ratio")
        @JsonAlias("costRatio")
        @Schema(description = "Tỷ lệ giá vốn mặc định (ví dụ 0.70)", example = "0.70")
        private BigDecimal costRatio;

        @JsonProperty("item_costs")
        @JsonAlias("itemCosts")
        @Schema(description = "Map product_id -> giá gốc mỗi đơn vị sản phẩm (tùy chọn)")
        private Map<Integer, BigDecimal> itemCosts;

        @JsonProperty("product_items")
        @JsonAlias("productItems")
        @Schema(description = "Danh sách chi tiết {product_id, total_sold, revenue, cost} theo đề bài (tùy chọn)")
        private List<ProductReportInput> productItems;

        public Integer getOrderId() {
            return orderId;
        }

        public void setOrderId(Integer orderId) {
            this.orderId = orderId;
        }

        public BigDecimal getCostRatio() {
            return costRatio;
        }

        public void setCostRatio(BigDecimal costRatio) {
            this.costRatio = costRatio;
        }

        public Map<Integer, BigDecimal> getItemCosts() {
            return itemCosts;
        }

        public void setItemCosts(Map<Integer, BigDecimal> itemCosts) {
            this.itemCosts = itemCosts;
        }

        public List<ProductReportInput> getProductItems() {
            return productItems;
        }

        public void setProductItems(List<ProductReportInput> productItems) {
            this.productItems = productItems;
        }
    }

    /**
     * Report parameter item matching Lab 6 specification: {product_id, total_sold, revenue, cost}.
     */
    public static class ProductReportInput {

        @JsonProperty("product_id")
        @JsonAlias("productId")
        private Integer productId;

        @JsonProperty("total_sold")
        @JsonAlias("totalSold")
        private Integer totalSold;

        private BigDecimal revenue;
        private BigDecimal cost;

        public Integer getProductId() {
            return productId;
        }

        public void setProductId(Integer productId) {
            this.productId = productId;
        }

        public Integer getTotalSold() {
            return totalSold;
        }

        public void setTotalSold(Integer totalSold) {
            this.totalSold = totalSold;
        }

        public BigDecimal getRevenue() {
            return revenue;
        }

        public void setRevenue(BigDecimal revenue) {
            this.revenue = revenue;
        }

        public BigDecimal getCost() {
            return cost;
        }

        public void setCost(BigDecimal cost) {
            this.cost = cost;
        }
    }
}
