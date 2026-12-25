package com.stockflow.dto;
import jakarta.validation.constraints.*;
public class InventoryDtos {
 public record InventoryResponse(Long productId,int availableStock,int reservedStock){}
 /** quantityToAdd may be negative for a correction, but stock can never go below zero. */
 public record StockUpdateRequest(@NotNull Integer quantityToAdd){}
}
