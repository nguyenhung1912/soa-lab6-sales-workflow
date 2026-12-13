package com.soa.workflow.service;

import com.soa.workflow.dto.AuthResponse;
import com.soa.workflow.dto.LoginRequest;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.PlaceOrderWorkflowRequest;
import com.soa.workflow.dto.ProductDto;
import com.soa.workflow.dto.ProductReportDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import com.soa.workflow.dto.WorkflowStepRequests;

import java.util.List;
import java.util.Map;

/**
 * High-level abstraction for the SOA Sales Process Orchestrator (DIP).
 */
public interface SalesWorkflowOrchestrator {

    AuthResponse login(LoginRequest request);

    Map<String, Object> checkSystemHealth();

    List<ProductDto> getProducts();

    List<OrderDto> getOrders();

    OrderDto getOrderById(Integer orderId);

    WorkflowExecutionResult placeOrderAndDeductStock(PlaceOrderWorkflowRequest request);

    WorkflowExecutionResult completeOrderFulfillment(Integer orderId, WorkflowStepRequests.CompleteOrderRequest request);

    WorkflowExecutionResult generateReportsForOrder(WorkflowStepRequests.GenerateReportsRequest request);

    WorkflowExecutionResult executeFullCheckoutWorkflow(PlaceOrderWorkflowRequest request);

    List<OrderReportDto> getAllOrderReports();

    OrderReportDto getOrderReportById(Integer id);

    List<ProductReportDto> getAllProductReports(Integer productId);

    ProductReportDto getProductReportById(Integer id);

    WorkflowExecutionResult.SalesAnalyticsSummary getSalesAnalyticsSummary();
}
