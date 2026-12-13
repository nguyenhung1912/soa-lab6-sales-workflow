package com.soa.workflow.controller;

import com.soa.workflow.client.AuthServiceClient;
import com.soa.workflow.client.OrderServiceClient;
import com.soa.workflow.client.ProductServiceClient;
import com.soa.workflow.client.ReportingServiceClient;
import com.soa.workflow.dto.AuthResponse;
import com.soa.workflow.dto.LoginRequest;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.ProductDto;
import com.soa.workflow.dto.ProductReportDto;
import com.soa.workflow.exception.DownstreamServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests covering JWT security, step-by-step workflow, full checkout,
 * analytics calculation, and SOA Saga compensation rollback.
 */
@SpringBootTest
class SalesWorkflowIntegrationTest {

    private static final String VALID_HEADER = "Bearer valid-test-jwt";

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private AuthServiceClient authServiceClient;

    @MockitoBean
    private ProductServiceClient productServiceClient;

    @MockitoBean
    private OrderServiceClient orderServiceClient;

    @MockitoBean
    private ReportingServiceClient reportingServiceClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        when(authServiceClient.getServiceKey()).thenReturn("auth_service_8080");
        when(productServiceClient.getServiceKey()).thenReturn("product_service_8081");
        when(orderServiceClient.getServiceKey()).thenReturn("order_service_8082");
        when(reportingServiceClient.getServiceKey()).thenReturn("reporting_service_8083");

        when(authServiceClient.validateToken(VALID_HEADER))
                .thenReturn(new AuthResponse(true, "Token hợp lệ", "valid-test-jwt", "admin"));
    }

    @Test
    void healthAndLoginShouldBePublic() throws Exception {
        when(authServiceClient.isHealthy()).thenReturn(true);
        when(productServiceClient.isHealthy()).thenReturn(true);
        when(orderServiceClient.isHealthy()).thenReturn(true);
        when(reportingServiceClient.isHealthy()).thenReturn(true);
        when(authServiceClient.login(any(LoginRequest.class)))
                .thenReturn(new AuthResponse(true, "Đăng nhập thành công", "jwt-123", "admin"));

        mockMvc.perform(get("/api/workflow/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.workflow_orchestrator_8084").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists());

        mockMvc.perform(post("/api/workflow/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userName\":\"testuser\",\"password\":\"test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.token").value("jwt-123"));
    }

    @Test
    void protectedEndpointShouldRejectRequestWithoutJwt() throws Exception {
        mockMvc.perform(get("/api/workflow/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void fullCheckoutWorkflowShouldOrchestrateAllServicesEndToEnd() throws Exception {
        ProductDto p1 = new ProductDto(1, "Laptop Dell XPS", "Ultrabook", new BigDecimal("20000000"), 10);
        ProductDto p1After = new ProductDto(1, "Laptop Dell XPS", "Ultrabook", new BigDecimal("20000000"), 8);

        OrderDto headerOrder = new OrderDto();
        headerOrder.setId(101);
        headerOrder.setCustomerName("Nguyễn Văn An");
        headerOrder.setCustomerEmail("an@example.com");
        headerOrder.setStatus("pending");

        OrderDto.OrderItemDto item1 = new OrderDto.OrderItemDto();
        item1.setId(501);
        item1.setOrderId(101);
        item1.setProductId(1);
        item1.setProductName("Laptop Dell XPS");
        item1.setQuantity(2);
        item1.setUnitPrice(new BigDecimal("20000000"));
        item1.setTotalPrice(new BigDecimal("40000000"));

        OrderDto populatedOrder = new OrderDto();
        populatedOrder.setId(101);
        populatedOrder.setCustomerName("Nguyễn Văn An");
        populatedOrder.setCustomerEmail("an@example.com");
        populatedOrder.setStatus("pending");
        populatedOrder.setTotalAmount(new BigDecimal("40000000"));
        populatedOrder.setItems(List.of(item1));

        OrderDto completedOrder = new OrderDto();
        completedOrder.setId(101);
        completedOrder.setCustomerName("Nguyễn Văn An");
        completedOrder.setCustomerEmail("an@example.com");
        completedOrder.setStatus("completed");
        completedOrder.setTotalAmount(new BigDecimal("40000000"));
        completedOrder.setItems(List.of(item1));

        OrderReportDto orderReport = new OrderReportDto();
        orderReport.setId(11);
        orderReport.setOrderId(101);
        orderReport.setTotalRevenue(new BigDecimal("40000000.00"));
        orderReport.setTotalCost(new BigDecimal("28000000.00"));
        orderReport.setTotalProfit(new BigDecimal("12000000.00"));

        ProductReportDto productReport = new ProductReportDto();
        productReport.setId(21);
        productReport.setProductId(1);
        productReport.setTotalSold(2);
        productReport.setStockQuantity(8);
        productReport.setRevenue(new BigDecimal("40000000.00"));
        productReport.setCost(new BigDecimal("28000000.00"));
        productReport.setProfit(new BigDecimal("12000000.00"));

        when(productServiceClient.getProductById(1)).thenReturn(p1);
        when(orderServiceClient.createOrderHeader("Nguyễn Văn An", "an@example.com")).thenReturn(headerOrder);
        when(orderServiceClient.createOrderItem(eq(101), eq(1), eq("Laptop Dell XPS"), eq(2), any())).thenReturn(item1);
        when(productServiceClient.updateProductQuantity(p1, 8)).thenReturn(p1After);
        when(orderServiceClient.getOrderById(101)).thenReturn(populatedOrder, completedOrder);
        when(orderServiceClient.updateOrderStatus(101, "completed")).thenReturn(completedOrder);
        when(reportingServiceClient.createOrderReport(eq(101), any(), any())).thenReturn(orderReport);
        when(reportingServiceClient.createProductReport(eq(1), any(), any())).thenReturn(productReport);

        String body = """
                {
                  "customer_name": "Nguyễn Văn An",
                  "customer_email": "an@example.com",
                  "cost_ratio": 0.70,
                  "payment_method": "VNPAY",
                  "shipping_provider": "GHN Express",
                  "items": [
                    { "product_id": 1, "quantity": 2, "unit_price": 20000000 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/workflow/checkout/full")
                        .header("Authorization", VALID_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.workflowMode").value("FULL_CHECKOUT_WORKFLOW"))
                .andExpect(jsonPath("$.data.order.id").value(101))
                .andExpect(jsonPath("$.data.order.status").value("completed"))
                .andExpect(jsonPath("$.data.orderReport.total_profit").value(12000000.00))
                .andExpect(jsonPath("$.data.productReports[0].stock_quantity").value(8))
                .andExpect(jsonPath("$.data.apiTraces.length()").value(9));

        verify(productServiceClient).updateProductQuantity(p1, 8);
        verify(orderServiceClient).updateOrderStatus(101, "completed");
        verify(reportingServiceClient).createOrderReport(eq(101), any(), any());
        verify(reportingServiceClient).createProductReport(eq(1), any(), any());
    }

    @Test
    void placeOrderShouldCompensateStockAndDeleteOrderWhenInventoryUpdateFails() throws Exception {
        ProductDto p1 = new ProductDto(1, "SP A", "Desc A", new BigDecimal("100000"), 10);
        ProductDto p2 = new ProductDto(2, "SP B", "Desc B", new BigDecimal("200000"), 5);
        ProductDto p1Deducted = new ProductDto(1, "SP A", "Desc A", new BigDecimal("100000"), 8);

        OrderDto headerOrder = new OrderDto();
        headerOrder.setId(202);
        headerOrder.setStatus("pending");

        when(productServiceClient.getProductById(1)).thenReturn(p1);
        when(productServiceClient.getProductById(2)).thenReturn(p2);
        when(orderServiceClient.createOrderHeader("Khách Rollback", "rb@example.com")).thenReturn(headerOrder);
        when(orderServiceClient.createOrderItem(eq(202), anyInt(), any(), anyInt(), any()))
                .thenReturn(new OrderDto.OrderItemDto());
        when(productServiceClient.updateProductQuantity(p1, 8)).thenReturn(p1Deducted);
        when(productServiceClient.updateProductQuantity(p2, 4))
                .thenThrow(new DownstreamServiceException(503, "Product Service tạm gián đoạn"));

        String body = """
                {
                  "customer_name": "Khách Rollback",
                  "customer_email": "rb@example.com",
                  "items": [
                    { "product_id": 1, "quantity": 2 },
                    { "product_id": 2, "quantity": 1 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/workflow/orders")
                        .header("Authorization", VALID_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));

        // Verify SOA Saga compensation executed: restore p1 stock to 10 and delete incomplete order 202
        verify(productServiceClient).updateProductQuantity(p1, 10);
        verify(orderServiceClient).deleteOrderForRollback(202);
    }

    @Test
    void analyticsEndpointShouldAggregateRevenueCostAndProfitMargin() throws Exception {
        ProductReportDto child = new ProductReportDto();
        child.setTotalSold(3);

        OrderReportDto r1 = new OrderReportDto();
        r1.setId(1);
        r1.setOrderId(10);
        r1.setTotalRevenue(new BigDecimal("1000000"));
        r1.setTotalCost(new BigDecimal("700000"));
        r1.setTotalProfit(new BigDecimal("300000"));
        r1.setProductReports(List.of(child));

        when(reportingServiceClient.getAllOrderReports()).thenReturn(List.of(r1));
        when(reportingServiceClient.getAllProductReports(null)).thenReturn(List.of(child));

        mockMvc.perform(get("/api/workflow/analytics")
                        .header("Authorization", VALID_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalOrderReports").value(1))
                .andExpect(jsonPath("$.data.totalUnitsSold").value(3))
                .andExpect(jsonPath("$.data.totalRevenue").value(1000000))
                .andExpect(jsonPath("$.data.totalProfit").value(300000))
                .andExpect(jsonPath("$.data.profitMarginPercent").value(30.00));
    }
}
