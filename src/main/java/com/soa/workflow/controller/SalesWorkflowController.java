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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 * REST API exposing both step-by-step and full-checkout sales orchestration workflows.
 */
@RestController
@RequestMapping("/api/workflow")
@Tag(name = "Sales Workflow Orchestration API (Lab 6)", description = "Điều phối quy trình bán hàng chuẩn SOA: Auth (8080) -> Product (8081) -> Order (8082) -> Reporting (8083)")
public class SalesWorkflowController {

    private final SalesWorkflowOrchestrator orchestratorService;

    public SalesWorkflowController(SalesWorkflowOrchestrator orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    @GetMapping("/health")
    @SecurityRequirements
    @Operation(summary = "Kiểm tra trạng thái kết nối 5 dịch vụ SOA", description = "Kiểm tra sức khỏe Auth (8080), Product (8081), Order (8082), Reporting (8083) và Orchestrator (8084)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        return ResponseEntity.ok(ApiResponse.ok("Trạng thái các dịch vụ SOA", orchestratorService.checkSystemHealth()));
    }

    @PostMapping("/auth/login")
    @SecurityRequirements
    @Operation(summary = "Bước 0: Đăng nhập lấy JWT Token", description = "Ủy quyền đăng nhập tới Auth Service (POST localhost:8080/login)")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(orchestratorService.login(request));
    }

    @GetMapping("/products")
    @Operation(summary = "Bước 1: Lấy danh sách sản phẩm", description = "Gọi GET localhost:8081/products để khách hàng chọn sản phẩm")
    public ResponseEntity<List<ProductDto>> getProducts() {
        return ResponseEntity.ok(orchestratorService.getProducts());
    }

    @GetMapping("/orders")
    @Operation(summary = "Lấy danh sách đơn hàng hiện có", description = "Gọi GET localhost:8082/orders")
    public ResponseEntity<List<OrderDto>> getOrders() {
        return ResponseEntity.ok(orchestratorService.getOrders());
    }

    @GetMapping("/orders/{id}")
    @Operation(summary = "Lấy chi tiết một đơn hàng", description = "Gọi GET localhost:8082/orders/{id}")
    public ResponseEntity<OrderDto> getOrderById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getOrderById(id));
    }

    @PostMapping("/orders")
    @Operation(
            summary = "Bước 2: Tạo đơn hàng, thêm sản phẩm và trừ tồn kho",
            description = "Điều phối tuần tự: POST 8082/orders -> POST 8082/order_items -> PUT 8081/products/{id} (có tự động rollback nếu lỗi)")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> placeOrder(
            @RequestBody PlaceOrderWorkflowRequest request) {
        WorkflowExecutionResult result = orchestratorService.placeOrderAndDeductStock(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Đã tạo đơn hàng #" + result.getOrder().getId() + " và cập nhật tồn kho thành công", result));
    }

    @PutMapping("/orders/{id}/complete")
    @Operation(
            summary = "Bước 3: Thanh toán, vận chuyển & cập nhật trạng thái đơn hàng",
            description = "Giả lập hoàn thành thanh toán & vận chuyển bên thứ 3, sau đó gọi PUT 8082/orders/{id} với status = 'completed'")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> completeOrder(
            @PathVariable("id") Integer id,
            @RequestBody(required = false) WorkflowStepRequests.CompleteOrderRequest request) {
        WorkflowExecutionResult result = orchestratorService.completeOrderFulfillment(id, request);
        return ResponseEntity.ok(ApiResponse.ok(
                "Đã hoàn tất thanh toán/vận chuyển và cập nhật trạng thái đơn hàng #" + id, result));
    }

    @PostMapping("/reports/generate")
    @Operation(
            summary = "Bước 4: Tạo báo cáo đơn hàng và báo cáo sản phẩm",
            description = "Gọi POST 8083/reports/orders và POST 8083/reports/products cho từng sản phẩm trong đơn hàng")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> generateReports(
            @RequestBody WorkflowStepRequests.GenerateReportsRequest request) {
        WorkflowExecutionResult result = orchestratorService.generateReportsForOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Đã tạo báo cáo đơn hàng và báo cáo sản phẩm thành công", result));
    }

    @PostMapping("/checkout/full")
    @Operation(
            summary = "Quy trình trọn gói (1-Click Full Checkout)",
            description = "Tự động điều phối toàn bộ quy trình: Tạo đơn -> Thêm order_items -> Trừ tồn kho -> Thanh toán/Vận chuyển -> Cập nhật completed -> Tạo báo cáo đơn hàng & sản phẩm")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult>> executeFullCheckout(
            @RequestBody PlaceOrderWorkflowRequest request) {
        WorkflowExecutionResult result = orchestratorService.executeFullCheckoutWorkflow(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Hoàn tất toàn bộ quy trình mua hàng & lập báo cáo cho đơn #" + result.getOrder().getId(), result));
    }

    @GetMapping("/analytics")
    @Operation(
            summary = "Bước 5: Thống kê bán hàng tổng hợp",
            description = "Gọi GET 8083/reports/orders và GET 8083/reports/products, tính toán tổng doanh thu, chi phí, lợi nhuận và biên lợi nhuận")
    public ResponseEntity<ApiResponse<WorkflowExecutionResult.SalesAnalyticsSummary>> getAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok("Thống kê bán hàng tổng hợp", orchestratorService.getSalesAnalyticsSummary()));
    }

    @GetMapping("/reports/orders")
    @Operation(summary = "Bước 5.1: Danh sách báo cáo đơn hàng", description = "Gọi GET localhost:8083/reports/orders")
    public ResponseEntity<List<OrderReportDto>> getAllOrderReports() {
        return ResponseEntity.ok(orchestratorService.getAllOrderReports());
    }

    @GetMapping("/reports/orders/{id}")
    @Operation(summary = "Bước 5.2: Chi tiết một báo cáo đơn hàng", description = "Gọi GET localhost:8083/reports/orders/{id}")
    public ResponseEntity<OrderReportDto> getOrderReportById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getOrderReportById(id));
    }

    @GetMapping("/reports/products")
    @Operation(summary = "Bước 5.3: Danh sách báo cáo sản phẩm", description = "Gọi GET localhost:8083/reports/products")
    public ResponseEntity<List<ProductReportDto>> getAllProductReports(
            @RequestParam(value = "productId", required = false) Integer productId) {
        return ResponseEntity.ok(orchestratorService.getAllProductReports(productId));
    }

    @GetMapping("/reports/products/{id}")
    @Operation(summary = "Bước 5.4: Chi tiết một báo cáo sản phẩm", description = "Gọi GET localhost:8083/reports/products/{id}")
    public ResponseEntity<ProductReportDto> getProductReportById(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(orchestratorService.getProductReportById(id));
    }
}
