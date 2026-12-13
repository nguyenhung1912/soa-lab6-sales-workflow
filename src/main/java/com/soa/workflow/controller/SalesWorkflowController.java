package com.soa.workflow.controller;

import com.soa.workflow.dto.ApiResponse;
import com.soa.workflow.dto.AuthResponse;
import com.soa.workflow.dto.LoginRequest;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.PlaceOrderWorkflowRequest;
import com.soa.workflow.dto.ProductDto;
import com.soa.workflow.dto.ProductReportDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import com.soa.workflow.dto.WorkflowStepRequests;
import com.soa.workflow.service.SalesWorkflowOrchestrator;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST controller for sales workflow APIs.
 */
@RestController
@RequestMapping("/api/workflow")
public class SalesWorkflowController {

    private final SalesWorkflowOrchestrator orchestratorService;

    public SalesWorkflowController(SalesWorkflowOrchestrator orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    @GetMapping("/health")
    @SecurityRequirements
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        return ResponseEntity.ok(ApiResponse.ok("Trạng thái các dịch vụ SOA", orchestratorService.checkSystemHealth()));
    }

    @PostMapping("/auth/login")
    @SecurityRequirements
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(orchestratorService.login(request));
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductDto>> getProducts() {
        return ResponseEntity.ok(orchestratorService.getProducts());
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> getOrders() {
        return ResponseEntity.ok(orchestratorService.getOrders());
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderDto> getOrderById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getOrderById(id));
    }

    @PostMapping("/orders")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> placeOrder(
            @RequestBody PlaceOrderWorkflowRequest request) {
        WorkflowExecutionResult result = orchestratorService.placeOrderAndDeductStock(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(
                        "Đã tạo đơn hàng #" + result.getOrder().getId() + " và cập nhật tồn kho thành công", result));
    }

    @PutMapping("/orders/{id}/complete")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> completeOrder(
            @PathVariable("id") Integer id,
            @RequestBody(required = false) WorkflowStepRequests.CompleteOrderRequest request) {
        WorkflowExecutionResult result = orchestratorService.completeOrderFulfillment(id, request);
        return ResponseEntity.ok(ApiResponse.ok(
                "Đã hoàn tất thanh toán/vận chuyển và cập nhật trạng thái đơn hàng #" + id, result));
    }

    @PostMapping("/reports/generate")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> generateReports(
            @RequestBody WorkflowStepRequests.GenerateReportsRequest request) {
        WorkflowExecutionResult result = orchestratorService.generateReportsForOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Đã tạo báo cáo đơn hàng và báo cáo sản phẩm thành công", result));
    }

    @PostMapping("/checkout/full")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> executeFullCheckout(
            @RequestBody PlaceOrderWorkflowRequest request) {
        WorkflowExecutionResult result = orchestratorService.executeFullCheckoutWorkflow(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(
                        "Hoàn tất toàn bộ quy trình mua hàng & lập báo cáo cho đơn #" + result.getOrder().getId(),
                        result));
    }

    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult.SalesAnalyticsSummary>> getAnalytics() {
        return ResponseEntity
                .ok(ApiResponse.ok("Thống kê bán hàng tổng hợp", orchestratorService.getSalesAnalyticsSummary()));
    }

    @GetMapping("/reports/orders")
    public ResponseEntity<List<OrderReportDto>> getAllOrderReports() {
        return ResponseEntity.ok(orchestratorService.getAllOrderReports());
    }

    @GetMapping("/reports/orders/{id}")
    public ResponseEntity<OrderReportDto> getOrderReportById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getOrderReportById(id));
    }

    @GetMapping("/reports/products")
    public ResponseEntity<List<ProductReportDto>> getAllProductReports(
            @RequestParam(value = "productId", required = false) Integer productId) {
        return ResponseEntity.ok(orchestratorService.getAllProductReports(productId));
    }

    @GetMapping("/reports/products/{id}")
    public ResponseEntity<ProductReportDto> getProductReportById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getProductReportById(id));
    }
}
