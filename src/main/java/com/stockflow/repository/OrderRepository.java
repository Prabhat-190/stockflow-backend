package com.stockflow.repository;
import com.stockflow.entity.*; import jakarta.persistence.LockModeType;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.math.BigDecimal; import java.util.*;
public interface OrderRepository extends JpaRepository<Order,Long>{
 Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId,Pageable pageable);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select o from Order o where o.id=:id")
 Optional<Order> findByIdForUpdate(@Param("id")Long id);
 Optional<Order> findByUserIdAndIdempotencyKey(Long userId,String key);
 long countByOrderStatus(OrderStatus status);
 @Query("select coalesce(sum(o.totalAmount),0) from Order o where o.orderStatus=com.stockflow.entity.OrderStatus.CONFIRMED")
 BigDecimal confirmedRevenue();
}
