package com.stockflow.repository;
import com.stockflow.entity.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface PaymentRepository extends JpaRepository<Payment,Long>{
 Optional<Payment> findByOrderId(Long orderId); long countByPaymentStatus(PaymentStatus s);
}
