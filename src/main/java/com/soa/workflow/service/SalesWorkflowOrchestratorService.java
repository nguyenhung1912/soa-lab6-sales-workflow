package com.soa.workflow.service;

import com.soa.workflow.client.AuthServiceClient;
import com.soa.workflow.client.OrderServiceClient;
import com.soa.workflow.client.ProductServiceClient;
import com.soa.workflow.dto.AuthResponse;
import com.soa.workflow.dto.LoginRequest;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.PlaceOrderWorkflowRequest;
import com.soa.workflow.dto.ProductDto;
import com.soa.workflow.dto.ProductReportDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import com.soa.workflow.dto.WorkflowStepRequests;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure SOA Orchestrator coordinating single-responsibility step services
 * across Auth (8080), Product (8081), Order (8082), and Reporting (8083).
 */
@Service
public class SalesWorkflowOrchestratorService implements SalesWorkflowOrchestrator {

    private final AuthServiceClient authServiceClient;
    private final ProductServiceClient productServiceClient;
    private final OrderServiceClient orderServiceClient;
    private final SystemHealthService systemHealthService;
    private final OrderPlacementService orderPlacementService;
    private final FulfillmentService fulfillmentService;
    private final SalesReportingWorkflowService reportingWorkflowService;

    public SalesWorkflowOrchestratorService(
            AuthServiceClient authServiceClient,
            ProductServiceClient productServiceClient,
            OrderServiceClient orderServiceClient,
            SystemHealthService systemHealthService,
            OrderPlacementService orderPlacementService,
            FulfillmentService fulfillmentService,
            SalesReportingWorkflowService reportingWorkflowService) {
        this.authServiceClient = authServiceClient;
        this.productServiceClient = productServiceClient;
        this.orderServiceClient = orderServiceClient;
        this.systemHealthService = systemHealthService;
        this.orderPlacementService = orderPlacementService;
        this.fulfillmentService = fulfillmentService;
        this.reportingWorkflowService = reportingWorkflowService;
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        if (request == null || isBlank(request.getUserName()) || isBlank(request.getPassword())) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ userName và password");
        }
        return authServiceClient.login(request);
    }

    @Override
    public Map<String, Object> checkSystemHealth() {
        return systemHealthService.checkAllServices();
    }

    @Override
    public List<ProductDto> getProducts() {
        return productServiceClient.getAllProducts();
    }

    @Override
    public List<OrderDto> getOrders() {
        return orderServiceClient.getAllOrders();
    }

    @Override
    public OrderDto getOrderById(Integer orderId) {
        return orderServiceClient.getOrderById(orderId);
    }

    @Override
    public WorkflowExecutionResult placeOrderAndDeductStock(PlaceOrderWorkflowRequest request) {
        return orderPlacementService.placeOrderAndDeductStock(request);
    }

    @Override
    public WorkflowExecutionResult completeOrderFulfillment(Integer orderId,
            WorkflowStepRequests.CompleteOrderRequest request) {
        return fulfillmentService.completeOrderFulfillment(orderId, request);
    }

    @Override
    public WorkflowExecutionResult generateReportsForOrder(WorkflowStepRequests.GenerateReportsRequest request) {
        return reportingWorkflowService.generateReportsForOrder(request);
    }

    @Override
    public WorkflowExecutionResult executeFullCheckoutWorkflow(PlaceOrderWorkflowRequest request) {
        WorkflowExecutionResult fullResult = new WorkflowExecutionResult();
        fullResult.setWorkflowMode("FULL_CHECKOUT_WORKFLOW");

        WorkflowExecutionResult step2 = orderPlacementService.placeOrderAndDeductStock(request);
        fullResult.setOrder(step2.getOrder());
        fullResult.setUpdatedProducts(step2.getUpdatedProducts());
        fullResult.getApiTraces().addAll(step2.getApiTraces());

        WorkflowStepRequests.CompleteOrderRequest completeReq = new WorkflowStepRequests.CompleteOrderRequest();
        completeReq.setStatus("completed");
        completeReq.setPaymentMethod(request.getPaymentMethod());
        completeReq.setShippingProvider(request.getShippingProvider());
        WorkflowExecutionResult step3 = fulfillmentService.completeOrderFulfillment(
                step2.getOrder().getId(), completeReq);
        fullResult.setOrder(step3.getOrder());
        fullResult.setFulfillment(step3.getFulfillment());
        fullResult.getApiTraces().addAll(step3.getApiTraces());

        WorkflowStepRequests.GenerateReportsRequest reportReq = buildGenerateReportsRequest(
                step2.getOrder().getId(), request);
        WorkflowExecutionResult step4 = reportingWorkflowService.generateReportsForOrder(reportReq);
        fullResult.setOrderReport(step4.getOrderReport());
        fullResult.setProductReports(step4.getProductReports());
        fullResult.getApiTraces().addAll(step4.getApiTraces());

        return fullResult;
    }

    @Override
    public List<OrderReportDto> getAllOrderReports() {
        return reportingWorkflowService.getAllOrderReports();
    }

    @Override
    public OrderReportDto getOrderReportById(Integer id) {
        return reportingWorkflowService.getOrderReportById(id);
    }

    @Override
    public List<ProductReportDto> getAllProductReports(Integer productId) {
        return reportingWorkflowService.getAllProductReports(productId);
    }

    @Override
    public ProductReportDto getProductReportById(Integer id) {
        return reportingWorkflowService.getProductReportById(id);
    }

    @Override
    public WorkflowExecutionResult.SalesAnalyticsSummary getSalesAnalyticsSummary() {
        return reportingWorkflowService.getSalesAnalyticsSummary();
    }

    private WorkflowStepRequests.GenerateReportsRequest buildGenerateReportsRequest(
            Integer orderId, PlaceOrderWorkflowRequest request) {
        WorkflowStepRequests.GenerateReportsRequest reportReq = new WorkflowStepRequests.GenerateReportsRequest();
        reportReq.setOrderId(orderId);
        reportReq.setCostRatio(request.getCostRatio());

        Map<Integer, BigDecimal> itemCosts = new LinkedHashMap<>();
        for (PlaceOrderWorkflowRequest.OrderLineInput line : request.getItems()) {
            if (line.getCost() != null && line.getCost().compareTo(BigDecimal.ZERO) >= 0) {
                itemCosts.put(line.getProductId(), line.getCost());
            }
        }
        if (!itemCosts.isEmpty()) {
            reportReq.setItemCosts(itemCosts);
        }
        return reportReq;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
