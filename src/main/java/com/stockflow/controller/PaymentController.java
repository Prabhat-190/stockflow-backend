package com.stockflow.controller;
import com.stockflow.dto.PaymentDtos.*; import com.stockflow.service.PaymentService; import com.stockflow.util.CurrentUser;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/payments") @Tag(name="Payments") @SecurityRequirement(name="bearerAuth")
public class PaymentController {
 private final PaymentService service; public PaymentController(PaymentService s){this.service=s;}
 @Operation(summary="Simulate payment. simulateSuccess=true confirms, false fails and restores stock.")
 @PostMapping ResponseEntity<PaymentResponse> pay(@Valid @RequestBody PaymentRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.pay(CurrentUser.get(),r));}
 @Operation(summary="Get payment for an order")
 @GetMapping("/{orderId}") PaymentResponse get(@PathVariable Long orderId){ return service.getByOrder(CurrentUser.get(),orderId);}
}
