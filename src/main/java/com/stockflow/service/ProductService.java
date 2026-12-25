package com.stockflow.service;
import com.stockflow.dto.*; import com.stockflow.dto.ProductDtos.*; import com.stockflow.entity.*;
import com.stockflow.exception.ProductNotFoundException; import com.stockflow.repository.*;
import org.slf4j.*; import org.springframework.cache.annotation.*; import org.springframework.data.domain.*;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
@Service
public class ProductService {
 private static final Logger log=LoggerFactory.getLogger(ProductService.class);
 private final ProductRepository products; private final InventoryRepository inventory;
 public ProductService(ProductRepository products,InventoryRepository inventory){this.products=products;this.inventory=inventory;}
 @Transactional
 @CacheEvict(value={"products","productList"},allEntries=true)
 public ProductResponse create(ProductRequest req){
  Product p=products.save(Product.builder().name(req.name()).description(req.description())
    .category(req.category()).price(req.price()).active(true).build());
  int stock=req.initialStock()==null?0:req.initialStock();
  inventory.save(Inventory.builder().product(p).availableStock(stock).reservedStock(0).build());
  log.info("Product created id={} initialStock={}",p.getId(),stock);
  return toResponse(p,stock);
 }
 @Transactional
 @CacheEvict(value={"products","productList"},allEntries=true)
 public ProductResponse update(Long id,ProductRequest req){
  Product p=findActive(id);
  p.setName(req.name()); p.setDescription(req.description()); p.setCategory(req.category()); p.setPrice(req.price());
  products.save(p); log.info("Product updated id={}",id);
  return toResponse(p,available(id));
 }
 /** Soft delete: row stays for old orders, product disappears from the catalogue. */
 @Transactional
 @CacheEvict(value={"products","productList"},allEntries=true)
 public void delete(Long id){ Product p=findActive(id); p.setActive(false); products.save(p); log.info("Product soft-deleted id={}",id); }
 @Cacheable(value="products",key="#id")
 public ProductResponse getById(Long id){ Product p=findActive(id); return toResponse(p,available(id)); }
 @Cacheable(value="productList",key="#name+'|'+#category+'|'+#minPrice+'|'+#maxPrice+'|'+#pageable.pageNumber+'|'+#pageable.pageSize+'|'+#pageable.sort")
 public PageResponse<ProductResponse> list(String name,String category,BigDecimal minPrice,BigDecimal maxPrice,Pageable pageable){
  // Stock shown here is display-only. Orders always re-read inventory from PostgreSQL under lock.
  return PageResponse.of(products.search(name,category,minPrice,maxPrice,pageable),
    p->toResponse(p,available(p.getId())));
 }
 public Product findActive(Long id){
  return products.findById(id).filter(Product::isActive)
    .orElseThrow(()->new ProductNotFoundException("Product not found: "+id));
 }
 private Integer available(Long productId){
  return inventory.findByProductId(productId).map(Inventory::getAvailableStock).orElse(0); }
 static ProductResponse toResponse(Product p,Integer stock){
  return new ProductResponse(p.getId(),p.getName(),p.getDescription(),p.getCategory(),p.getPrice(),
    p.isActive(),stock,p.getCreatedAt(),p.getUpdatedAt()); }
}
