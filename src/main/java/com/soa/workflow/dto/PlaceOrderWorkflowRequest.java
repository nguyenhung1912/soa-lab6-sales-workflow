package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Request DTO for placing an order.
 */
public class PlaceOrderWorkflowRequest {

    @JsonProperty("customer_name")
    @JsonAlias("customerName")
    private String customerName;

    @JsonProperty("customer_email")
    @JsonAlias("customerEmail")
    private String customerEmail;

    @JsonProperty("items")
    private List<OrderLineInput> items = new ArrayList<>();

    @JsonProperty("cost_ratio")
    @JsonAlias("costRatio")
    private BigDecimal costRatio;

    @JsonProperty("payment_method")
    @JsonAlias("paymentMethod")
    private String paymentMethod = "VNPAY";

    @JsonProperty("shipping_provider")
    @JsonAlias("shippingProvider")
    private String shippingProvider = "GHN Express";

    public PlaceOrderWorkflowRequest() {
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public List<OrderLineInput> getItems() {
        return items;
    }

    public void setItems(List<OrderLineInput> items) {
        this.items = items;
    }

    public BigDecimal getCostRatio() {
        return costRatio;
    }

    public void setCostRatio(BigDecimal costRatio) {
        this.costRatio = costRatio;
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

    /**
     * Order item input DTO.
     */
    public static class OrderLineInput {

        @JsonProperty("product_id")
        @JsonAlias("productId")
        private Integer productId;

        @JsonProperty("quantity")
        private Integer quantity;

        @JsonProperty("unit_price")
        @JsonAlias("unitPrice")
        private BigDecimal unitPrice;

        @JsonProperty("cost")
        @JsonAlias("unitCost")
        private BigDecimal cost;

        public OrderLineInput() {
        }

        public OrderLineInput(Integer productId, Integer quantity, BigDecimal unitPrice, BigDecimal cost) {
            this.productId = productId;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.cost = cost;
        }

        public Integer getProductId() {
            return productId;
        }

        public void setProductId(Integer productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public void setUnitPrice(BigDecimal unitPrice) {
            this.unitPrice = unitPrice;
        }

        public BigDecimal getCost() {
            return cost;
        }

        public void setCost(BigDecimal cost) {
            this.cost = cost;
        }
    }
}
