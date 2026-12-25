package com.stockflow.repository;
import com.stockflow.entity.Inventory; import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.util.*;
public interface InventoryRepository extends JpaRepository<Inventory,Long>{
 Optional<Inventory> findByProductId(Long productId);
 /** Pessimistic write lock: SELECT ... FOR UPDATE. Rows locked in product-id order to reduce deadlocks. */
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select i from Inventory i join fetch i.product p where p.id in :ids order by p.id asc")
 List<Inventory> findAllByProductIdsForUpdate(@Param("ids") Collection<Long> ids);
 long countByAvailableStockBetween(int min,int max);
 long countByAvailableStock(int stock);
}
