package com.stockflow.dto;
import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.LocalDateTime;
public class ProductDtos {
 public record ProductRequest(@NotBlank String name,@Size(max=1000) String description,@NotBlank String category,
   @NotNull @DecimalMin(value="0.01",message="price must be positive") BigDecimal price,
   @Min(value=0,message="initialStock cannot be negative") Integer initialStock){}
 public record ProductResponse(Long id,String name,String description,String category,BigDecimal price,boolean active,
   Integer availableStock,LocalDateTime createdAt,LocalDateTime updatedAt){}
}
