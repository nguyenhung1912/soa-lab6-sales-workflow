package com.soa.workflow.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Request payload for creating a sales order through the SOA workflow (Step 2 & Full Checkout).
 */
public class PlaceOrderWorkflowRequest {

    @JsonProperty("customer_name")
    @JsonAlias("customerName")
    @Schema(description = "Tên khách hàng", example = "Nguyễn Văn An")
    private String customerName;

    @JsonProperty("customer_email")
    @JsonAlias("customerEmail")
    @Schema(description = "Email khách hàng", example = "an.nguyen@example.com")
    private String customerEmail;

    @JsonProperty("items")
    @Schema(description = "Danh sách sản phẩm khách hàng chọn mua")
    private List<OrderLineInput> items = new ArrayList<>();

    @JsonProperty("cost_ratio")
    @JsonAlias("costRatio")
    @Schema(description = "Tỷ lệ giá vốn mặc định (ví dụ 0.70 = 70% giá bán) nếu không truyền giá gốc riêng", example = "0.70")
    private BigDecimal costRatio;

    @JsonProperty("payment_method")
    @JsonAlias("paymentMethod")
    @Schema(description = "Phương thức thanh toán giả lập (chỉ dùng trong Full Checkout)", example = "VNPAY")
    private String paymentMethod = "VNPAY";

    @JsonProperty("shipping_provider")
    @JsonAlias("shippingProvider")
    @Schema(description = "Đơn vị vận chuyển giả lập (chỉ dùng trong Full Checkout)", example = "GHN Express")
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
     * Single product line selected by the customer.
     */
    public static class OrderLineInput {

        @JsonProperty("product_id")
        @JsonAlias("productId")
        @Schema(description = "ID sản phẩm từ Product Service", example = "1")
        private Integer productId;

        @JsonProperty("quantity")
        @Schema(description = "Số lượng khách hàng đặt mua", example = "2")
        private Integer quantity;

        @JsonProperty("unit_price")
        @JsonAlias("unitPrice")
        @Schema(description = "Giá sản phẩm tại thời điểm đặt hàng (để trống sẽ lấy giá hiện tại từ Product Service)", example = "15000000")
        private BigDecimal unitPrice;

        @JsonProperty("cost")
        @JsonAlias("unitCost")
        @Schema(description = "Giá gốc mỗi đơn vị sản phẩm (tùy chọn cho bước lập báo cáo)")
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
