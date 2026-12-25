package com.stockflow.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDateTime;
public class PaymentDtos {
 /** simulateSuccess lets the demo client choose the mock outcome. No real gateway is called. */
 public record PaymentRequest(@NotNull Long orderId,boolean simulateSuccess){}
 public record PaymentResponse(Long id,Long orderId,BigDecimal amount,String paymentStatus,String transactionReference,LocalDateTime createdAt){}
}
