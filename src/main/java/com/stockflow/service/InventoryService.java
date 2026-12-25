package com.stockflow.service;
import com.stockflow.dto.InventoryDtos.*; import com.stockflow.entity.Inventory;
import com.stockflow.exception.ProductNotFoundException; import com.stockflow.repository.InventoryRepository;
import org.slf4j.*; import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.util.List;
@Service
public class InventoryService {
 private static final Logger log=LoggerFactory.getLogger(InventoryService.class);
 private final InventoryRepository inventory;
 public InventoryService(InventoryRepository inventory){this.inventory=inventory;}
 public InventoryResponse get(Long productId){
  Inventory i=inventory.findByProductId(productId)
    .orElseThrow(()->new ProductNotFoundException("Inventory not found for product: "+productId));
  return new InventoryResponse(productId,i.getAvailableStock(),i.getReservedStock());
 }
 @Transactional
 @CacheEvict(value={"products","productList"},allEntries=true)
 public InventoryResponse adjustStock(Long productId,int quantityToAdd){
  Inventory i=lockOne(productId);
  int next=i.getAvailableStock()+quantityToAdd;
  if(next<0) throw new IllegalArgumentException("Stock cannot go below zero. Available="+i.getAvailableStock());
  i.setAvailableStock(next); inventory.save(i);
  log.info("Inventory adjusted productId={} delta={} available={}",productId,quantityToAdd,next);
  return new InventoryResponse(productId,i.getAvailableStock(),i.getReservedStock());
 }
 /** Locks the row (SELECT ... FOR UPDATE) so stock changes are serialised per product. */
 Inventory lockOne(Long productId){
  List<Inventory> rows=inventory.findAllByProductIdsForUpdate(List.of(productId));
  if(rows.isEmpty()) throw new ProductNotFoundException("Inventory not found for product: "+productId);
  return rows.get(0);
 }
}
