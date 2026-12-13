package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Order report contract from Reporting Service (Lab 5 - Port 8083).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderReportDto {

    private Integer id;

    @JsonProperty("order_id")
    private Integer orderId;

    @JsonProperty("total_revenue")
    private BigDecimal totalRevenue;

    @JsonProperty("total_cost")
    private BigDecimal totalCost;

    @JsonProperty("total_profit")
    private BigDecimal totalProfit;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("product_reports")
    private List<ProductReportDto> productReports = new ArrayList<>();

    public OrderReportDto() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public List<ProductReportDto> getProductReports() {
        return productReports;
    }

    public void setProductReports(List<ProductReportDto> productReports) {
        this.productReports = productReports;
    }
}
