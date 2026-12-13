package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Request DTOs for workflow steps.
 */
public final class WorkflowStepRequests {

    private WorkflowStepRequests() {
    }

    /**
     * Complete order request DTO.
     */
    public static class CompleteOrderRequest {

        private String status = "completed";

        @JsonProperty("payment_method")
        @JsonAlias("paymentMethod")
        private String paymentMethod = "VNPAY";

        @JsonProperty("shipping_provider")
        @JsonAlias("shippingProvider")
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
     * Generate reports request DTO.
     */
    public static class GenerateReportsRequest {

        @JsonProperty("order_id")
        @JsonAlias("orderId")
        private Integer orderId;

        @JsonProperty("cost_ratio")
        @JsonAlias("costRatio")
        private BigDecimal costRatio;

        @JsonProperty("item_costs")
        @JsonAlias("itemCosts")
        private Map<Integer, BigDecimal> itemCosts;

        @JsonProperty("product_items")
        @JsonAlias("productItems")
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
     * Product report input DTO.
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
