package com.soa.workflow.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated result object returned by orchestration workflow steps and full checkout.
 */
public class WorkflowExecutionResult {

    private String workflowMode;
    private OrderDto order;
    private List<ProductDto> updatedProducts = new ArrayList<>();
    private ThirdPartyFulfillmentInfo fulfillment;
    private OrderReportDto orderReport;
    private List<ProductReportDto> productReports = new ArrayList<>();
    private List<ApiTraceEntry> apiTraces = new ArrayList<>();

    public String getWorkflowMode() {
        return workflowMode;
    }

    public void setWorkflowMode(String workflowMode) {
        this.workflowMode = workflowMode;
    }

    public OrderDto getOrder() {
        return order;
    }

    public void setOrder(OrderDto order) {
        this.order = order;
    }

    public List<ProductDto> getUpdatedProducts() {
        return updatedProducts;
    }

    public void setUpdatedProducts(List<ProductDto> updatedProducts) {
        this.updatedProducts = updatedProducts;
    }

    public ThirdPartyFulfillmentInfo getFulfillment() {
        return fulfillment;
    }

    public void setFulfillment(ThirdPartyFulfillmentInfo fulfillment) {
        this.fulfillment = fulfillment;
    }

    public OrderReportDto getOrderReport() {
        return orderReport;
    }

    public void setOrderReport(OrderReportDto orderReport) {
        this.orderReport = orderReport;
    }

    public List<ProductReportDto> getProductReports() {
        return productReports;
    }

    public void setProductReports(List<ProductReportDto> productReports) {
        this.productReports = productReports;
    }

    public List<ApiTraceEntry> getApiTraces() {
        return apiTraces;
    }

    public void setApiTraces(List<ApiTraceEntry> apiTraces) {
        this.apiTraces = apiTraces;
    }

    /**
     * Simulated third-party payment & shipping confirmation metadata.
     */
    public static class ThirdPartyFulfillmentInfo {
        private String paymentMethod;
        private String paymentTransactionId;
        private String paymentStatus;
        private String shippingProvider;
        private String trackingCode;
        private String shippingStatus;

        public ThirdPartyFulfillmentInfo() {
        }

        public ThirdPartyFulfillmentInfo(String paymentMethod, String paymentTransactionId, String paymentStatus,
                String shippingProvider, String trackingCode, String shippingStatus) {
            this.paymentMethod = paymentMethod;
            this.paymentTransactionId = paymentTransactionId;
            this.paymentStatus = paymentStatus;
            this.shippingProvider = shippingProvider;
            this.trackingCode = trackingCode;
            this.shippingStatus = shippingStatus;
        }

        public String getPaymentMethod() {
            return paymentMethod;
        }

        public void setPaymentMethod(String paymentMethod) {
            this.paymentMethod = paymentMethod;
        }

        public String getPaymentTransactionId() {
            return paymentTransactionId;
        }

        public void setPaymentTransactionId(String paymentTransactionId) {
            this.paymentTransactionId = paymentTransactionId;
        }

        public String getPaymentStatus() {
            return paymentStatus;
        }

        public void setPaymentStatus(String paymentStatus) {
            this.paymentStatus = paymentStatus;
        }

        public String getShippingProvider() {
            return shippingProvider;
        }

        public void setShippingProvider(String shippingProvider) {
            this.shippingProvider = shippingProvider;
        }

        public String getTrackingCode() {
            return trackingCode;
        }

        public void setTrackingCode(String trackingCode) {
            this.trackingCode = trackingCode;
        }

        public String getShippingStatus() {
            return shippingStatus;
        }

        public void setShippingStatus(String shippingStatus) {
            this.shippingStatus = shippingStatus;
        }
    }

    /**
     * Sales analytics summary computed from Reporting Service data for client dashboard.
     */
    public static class SalesAnalyticsSummary {
        private int totalOrderReports;
        private int totalProductReports;
        private int totalUnitsSold;
        private BigDecimal totalRevenue = BigDecimal.ZERO;
        private BigDecimal totalCost = BigDecimal.ZERO;
        private BigDecimal totalProfit = BigDecimal.ZERO;
        private BigDecimal profitMarginPercent = BigDecimal.ZERO;
        private List<OrderReportDto> orderReports = new ArrayList<>();
        private List<ProductReportDto> productReports = new ArrayList<>();

        public int getTotalOrderReports() {
            return totalOrderReports;
        }

        public void setTotalOrderReports(int totalOrderReports) {
            this.totalOrderReports = totalOrderReports;
        }

        public int getTotalProductReports() {
            return totalProductReports;
        }

        public void setTotalProductReports(int totalProductReports) {
            this.totalProductReports = totalProductReports;
        }

        public int getTotalUnitsSold() {
            return totalUnitsSold;
        }

        public void setTotalUnitsSold(int totalUnitsSold) {
            this.totalUnitsSold = totalUnitsSold;
        }

        public BigDecimal getTotalRevenue() {
            return totalRevenue;
        }

        public void setTotalRevenue(BigDecimal totalRevenue) {
            this.totalRevenue = totalRevenue;
        }

        public BigDecimal getTotalCost() {
            return totalCost;
        }

        public void setTotalCost(BigDecimal totalCost) {
            this.totalCost = totalCost;
        }

        public BigDecimal getTotalProfit() {
            return totalProfit;
        }

        public void setTotalProfit(BigDecimal totalProfit) {
            this.totalProfit = totalProfit;
        }

        public BigDecimal getProfitMarginPercent() {
            return profitMarginPercent;
        }

        public void setProfitMarginPercent(BigDecimal profitMarginPercent) {
            this.profitMarginPercent = profitMarginPercent;
        }

        public List<OrderReportDto> getOrderReports() {
            return orderReports;
        }

        public void setOrderReports(List<OrderReportDto> orderReports) {
            this.orderReports = orderReports;
        }

        public List<ProductReportDto> getProductReports() {
            return productReports;
        }

        public void setProductReports(List<ProductReportDto> productReports) {
            this.productReports = productReports;
        }
    }
}
