package com.stockflow.controller;
import com.stockflow.dto.*; import com.stockflow.dto.OrderDtos.OrderResponse;
import com.stockflow.service.*; import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement; import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.*; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin") @Tag(name="Admin") @SecurityRequirement(name="bearerAuth")
public class AdminController {
 private final AdminService admin; private final OrderService orders;
 public AdminController(AdminService a,OrderService o){this.admin=a;this.orders=o;}
 @Operation(summary="All orders (ADMIN)")
 @GetMapping("/orders") PageResponse<OrderResponse> all(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="10")int size){
  return orders.allOrders(PageRequest.of(page,Math.min(size,100),Sort.by(Sort.Direction.DESC,"createdAt")));}
 @Operation(summary="Dashboard statistics (ADMIN)")
 @GetMapping("/dashboard") DashboardResponse dashboard(){ return admin.dashboard();}
}
