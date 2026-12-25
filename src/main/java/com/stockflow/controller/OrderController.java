package com.stockflow.controller;
import com.stockflow.dto.*; import com.stockflow.dto.OrderDtos.*; import com.stockflow.service.OrderService; import com.stockflow.util.CurrentUser;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid;
import org.springframework.data.domain.*; import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/orders") @Tag(name="Orders") @SecurityRequirement(name="bearerAuth")
public class OrderController {
 private final OrderService service; public OrderController(OrderService s){this.service=s;}
 @Operation(summary="Place order (reserves stock). Optional Idempotency-Key header makes retries safe.")
 @PostMapping ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest r,
   @RequestHeader(value="Idempotency-Key",required=false)String idempotencyKey){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.createOrder(CurrentUser.get(),r,idempotencyKey));}
 @Operation(summary="Get one of my orders (ADMIN can view any)")
 @GetMapping("/{id}") OrderResponse get(@PathVariable Long id){ return service.getOrder(CurrentUser.get(),id);}
 @Operation(summary="My orders, newest first")
 @GetMapping("/my-orders") PageResponse<OrderResponse> mine(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="10")int size){
  return service.myOrders(CurrentUser.get(),PageRequest.of(page,Math.min(size,100)));}
 @Operation(summary="Cancel a PENDING order and restore stock")
 @PostMapping("/{id}/cancel") OrderResponse cancel(@PathVariable Long id){ return service.cancelOrder(CurrentUser.get(),id);}
}
