package com.stockflow.controller;
import com.stockflow.dto.*; import com.stockflow.dto.ProductDtos.*; import com.stockflow.service.ProductService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag; import jakarta.validation.Valid;
import org.springframework.data.domain.*; import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
@RestController @RequestMapping("/api/products") @Tag(name="Products")
public class ProductController {
 private final ProductService service; public ProductController(ProductService s){this.service=s;}
 @Operation(summary="List/search products (public). e.g. ?name=phone&category=Electronics&minPrice=100&maxPrice=5000&page=0&size=10&sort=price,asc")
 @GetMapping PageResponse<ProductResponse> list(@RequestParam(required=false)String name,
   @RequestParam(required=false)String category,@RequestParam(required=false)BigDecimal minPrice,
   @RequestParam(required=false)BigDecimal maxPrice,
   @RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="10")int size,
   @RequestParam(defaultValue="id,asc")String sort){
  String[] parts=sort.split(","); Sort.Direction dir=parts.length>1&&parts[1].equalsIgnoreCase("desc")?Sort.Direction.DESC:Sort.Direction.ASC;
  return service.list(name,category,minPrice,maxPrice,PageRequest.of(page,Math.min(size,100),Sort.by(dir,parts[0])));}
 @Operation(summary="Get product by id (public, cached)")
 @GetMapping("/{id}") ProductResponse get(@PathVariable Long id){ return service.getById(id);}
 @Operation(summary="Create product (ADMIN)",security=@SecurityRequirement(name="bearerAuth"))
 @PostMapping ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));}
 @Operation(summary="Update product (ADMIN)",security=@SecurityRequirement(name="bearerAuth"))
 @PutMapping("/{id}") ProductResponse update(@PathVariable Long id,@Valid @RequestBody ProductRequest r){ return service.update(id,r);}
 @Operation(summary="Soft-delete product (ADMIN)",security=@SecurityRequirement(name="bearerAuth"))
 @DeleteMapping("/{id}") ResponseEntity<Void> delete(@PathVariable Long id){ service.delete(id); return ResponseEntity.noContent().build();}
}
