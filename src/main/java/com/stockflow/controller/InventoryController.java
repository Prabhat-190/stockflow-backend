package com.stockflow.controller;
import com.stockflow.dto.InventoryDtos.*; import com.stockflow.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/inventory") @Tag(name="Inventory")
public class InventoryController {
 private final InventoryService service; public InventoryController(InventoryService s){this.service=s;}
 @Operation(summary="Check stock for a product",security=@SecurityRequirement(name="bearerAuth"))
 @GetMapping("/{productId}") InventoryResponse get(@PathVariable Long productId){ return service.get(productId);}
 @Operation(summary="Add/remove stock (ADMIN). quantityToAdd can be negative for correction.",security=@SecurityRequirement(name="bearerAuth"))
 @PatchMapping("/{productId}/stock") InventoryResponse adjust(@PathVariable Long productId,@Valid @RequestBody StockUpdateRequest r){
  return service.adjustStock(productId,r.quantityToAdd());}
}
