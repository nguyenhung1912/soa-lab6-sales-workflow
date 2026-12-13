package com.soa.workflow.service;

import com.soa.workflow.client.OrderServiceClient;
import com.soa.workflow.client.ReportingServiceClient;
import com.soa.workflow.dto.ApiTraceEntry;
import com.soa.workflow.dto.OrderDto;
import com.soa.workflow.dto.OrderReportDto;
import com.soa.workflow.dto.ProductReportDto;
import com.soa.workflow.dto.WorkflowExecutionResult;
import com.soa.workflow.dto.WorkflowStepRequests;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Single-responsibility service for Steps 4 & 5: generating order/product reports
 * and aggregating sales analytics KPIs via Reporting Service (SRP).
 */
@Service
public class SalesReportingWorkflowService {

    private final OrderServiceClient orderServiceClient;
    private final ReportingServiceClient reportingServiceClient;
    private final BigDecimal defaultCostRatio;

    public SalesReportingWorkflowService(
            OrderServiceClient orderServiceClient,
            ReportingServiceClient reportingServiceClient,
            @Value("${workflow.default.cost-ratio:0.70}") BigDecimal defaultCostRatio) {
        this.orderServiceClient = orderServiceClient;
        this.reportingServiceClient = reportingServiceClient;
        this.defaultCostRatio = defaultCostRatio;
    }

    public WorkflowExecutionResult generateReportsForOrder(WorkflowStepRequests.GenerateReportsRequest request) {
        if (request == null || request.getOrderId() == null) {
            throw new IllegalArgumentException("order_id không được để trống khi tạo báo cáo");
        }

        BigDecimal effectiveCostRatio = request.getCostRatio() != null ? request.getCostRatio() : defaultCostRatio;
        Map<Integer, BigDecimal> itemCosts = resolveUnitCostMap(request);

        WorkflowExecutionResult result = new WorkflowExecutionResult();
        result.setWorkflowMode("STEP_4_REPORTING");
        List<ApiTraceEntry> traces = result.getApiTraces();

        OrderDto order = orderServiceClient.getOrderById(request.getOrderId());
        result.setOrder(order);
        traces.add(new ApiTraceEntry("Step 4.0", "Order Service (8082)", "GET",
                "/orders/" + order.getId(), "200 OK",
                "Đọc thông tin đơn hàng #" + order.getId() + " (status=" + order.getStatus() + ")"));

        OrderReportDto orderReport = reportingServiceClient.createOrderReport(
                order.getId(), effectiveCostRatio, itemCosts);
        result.setOrderReport(orderReport);
        traces.add(new ApiTraceEntry("Step 4.1", "Reporting Service (8083)", "POST",
                "/reports/orders", "201 CREATED",
                "Tạo báo cáo đơn hàng #" + orderReport.getId() + " | Doanh thu=" + orderReport.getTotalRevenue()
                        + ", Chi phí=" + orderReport.getTotalCost() + ", Lợi nhuận=" + orderReport.getTotalProfit()));

        Set<Integer> productIds = collectProductIds(order, request);
        List<ProductReportDto> createdProductReports = new ArrayList<>();
        for (Integer productId : productIds) {
            ProductReportDto productReport = reportingServiceClient.createProductReport(
                    productId, itemCosts.get(productId), effectiveCostRatio);
            createdProductReports.add(productReport);
            traces.add(new ApiTraceEntry("Step 4.2", "Reporting Service (8083)", "POST",
                    "/reports/products", "201 CREATED",
                    "Tạo báo cáo sản phẩm #" + productReport.getId() + " cho SP #" + productId
                            + " | Đã bán=" + productReport.getTotalSold()
                            + ", Tồn kho=" + productReport.getStockQuantity()
                            + ", Lợi nhuận=" + productReport.getProfit()));
        }
        result.setProductReports(createdProductReports);
        return result;
    }

    public List<OrderReportDto> getAllOrderReports() {
        return reportingServiceClient.getAllOrderReports();
    }

    public OrderReportDto getOrderReportById(Integer id) {
        return reportingServiceClient.getOrderReportById(id);
    }

    public List<ProductReportDto> getAllProductReports(Integer productId) {
        return reportingServiceClient.getAllProductReports(productId);
    }

    public ProductReportDto getProductReportById(Integer id) {
        return reportingServiceClient.getProductReportById(id);
    }

    public WorkflowExecutionResult.SalesAnalyticsSummary getSalesAnalyticsSummary() {
        List<OrderReportDto> orderReports = reportingServiceClient.getAllOrderReports();
        List<ProductReportDto> productReports = reportingServiceClient.getAllProductReports(null);

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalProfit = BigDecimal.ZERO;
        int totalUnitsSold = 0;

        for (OrderReportDto report : orderReports) {
            if (report.getTotalRevenue() != null) {
                totalRevenue = totalRevenue.add(report.getTotalRevenue());
            }
            if (report.getTotalCost() != null) {
                totalCost = totalCost.add(report.getTotalCost());
            }
            if (report.getTotalProfit() != null) {
                totalProfit = totalProfit.add(report.getTotalProfit());
            }
            if (report.getProductReports() != null) {
                for (ProductReportDto child : report.getProductReports()) {
                    if (child.getTotalSold() != null) {
                        totalUnitsSold += child.getTotalSold();
                    }
                }
            }
        }

        BigDecimal marginPercent = BigDecimal.ZERO;
        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            marginPercent = totalProfit
                    .multiply(BigDecimal.valueOf(100))
                    .divide(totalRevenue, 2, RoundingMode.HALF_UP);
        }

        WorkflowExecutionResult.SalesAnalyticsSummary summary = new WorkflowExecutionResult.SalesAnalyticsSummary();
        summary.setTotalOrderReports(orderReports.size());
        summary.setTotalProductReports(productReports.size());
        summary.setTotalUnitsSold(totalUnitsSold);
        summary.setTotalRevenue(totalRevenue);
        summary.setTotalCost(totalCost);
        summary.setTotalProfit(totalProfit);
        summary.setProfitMarginPercent(marginPercent);
        summary.setOrderReports(orderReports);
        summary.setProductReports(productReports);
        return summary;
    }

    private Set<Integer> collectProductIds(OrderDto order, WorkflowStepRequests.GenerateReportsRequest request) {
        Set<Integer> productIds = new LinkedHashSet<>();
        if (order.getItems() != null) {
            for (OrderDto.OrderItemDto item : order.getItems()) {
                if (item.getProductId() != null) {
                    productIds.add(item.getProductId());
                }
            }
        }
        if (request.getProductItems() != null) {
            for (WorkflowStepRequests.ProductReportInput pItem : request.getProductItems()) {
                if (pItem.getProductId() != null) {
                    productIds.add(pItem.getProductId());
                }
            }
        }
        return productIds;
    }

    private Map<Integer, BigDecimal> resolveUnitCostMap(WorkflowStepRequests.GenerateReportsRequest request) {
        Map<Integer, BigDecimal> map = new LinkedHashMap<>();
        if (request.getItemCosts() != null) {
            map.putAll(request.getItemCosts());
        }
        if (request.getProductItems() != null) {
            for (WorkflowStepRequests.ProductReportInput item : request.getProductItems()) {
                if (item.getProductId() != null && item.getCost() != null
                        && item.getCost().compareTo(BigDecimal.ZERO) >= 0) {
                    map.putIfAbsent(item.getProductId(), item.getCost());
                }
            }
        }
        return map;
    }
}
