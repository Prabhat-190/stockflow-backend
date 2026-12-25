package com.stockflow.dto;
import java.math.BigDecimal;
public record DashboardResponse(long totalCustomers,long totalProducts,long totalOrders,long confirmedOrders,
 long pendingOrders,long cancelledOrders,long failedPayments,BigDecimal totalConfirmedRevenue,
 long lowStockProducts,long outOfStockProducts){}
