package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Product report contract from Reporting Service (Lab 5 - Port 8083).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductReportDto {

    private Integer id;

    @JsonProperty("order_report_id")
    private Integer orderReportId;

    @JsonProperty("product_id")
    private Integer productId;

    @JsonProperty("total_sold")
    private Integer totalSold;

    @JsonProperty("stock_quantity")
    private Integer stockQuantity;

    private BigDecimal revenue;
    private BigDecimal cost;
    private BigDecimal profit;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    public ProductReportDto() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderReportId() {
        return orderReportId;
    }

    public void setOrderReportId(Integer orderReportId) {
        this.orderReportId = orderReportId;
    }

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

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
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

    public BigDecimal getProfit() {
        return profit;
    }

    public void setProfit(BigDecimal profit) {
        this.profit = profit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
