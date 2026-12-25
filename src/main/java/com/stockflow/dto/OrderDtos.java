package com.stockflow.dto;
import jakarta.validation.*; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.List;
public class OrderDtos {
 public record OrderItemRequest(@NotNull Long productId,@Min(value=1,message="quantity must be at least 1") int quantity){}
 public record CreateOrderRequest(@NotEmpty @Valid List<OrderItemRequest> items){}
 public record OrderItemResponse(Long productId,String productName,int quantity,BigDecimal priceAtPurchase,BigDecimal subtotal){}
 public record OrderResponse(Long id,Long userId,BigDecimal totalAmount,String orderStatus,List<OrderItemResponse> items,LocalDateTime createdAt){}
}
