package com.stockflow.event;
import com.stockflow.entity.AuditLog; import com.stockflow.repository.AuditLogRepository;
import org.slf4j.*; import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.*;
/**
 * Audit rows are written in the SAME transaction as the order change: if the order
 * rolls back, the audit row rolls back with it, so the trail only contains real events.
 * (Writing audit in a REQUIRES_NEW transaction after commit would need a second pooled
 * connection while the first is still held - under concurrency that deadlocks the pool.
 * The 50-buyer integration test caught exactly that.)
 * Notifications are log-only here and fire AFTER_COMMIT, so users are never notified
 * about an order that did not actually commit.
 */
@Component
public class OrderEventListener {
 private static final Logger log=LoggerFactory.getLogger(OrderEventListener.class);
 private final AuditLogRepository audit;
 public OrderEventListener(AuditLogRepository audit){this.audit=audit;}
 @EventListener public void auditCreated(OrderCreatedEvent e){ save(e.orderId(),"ORDER_CREATED",e.details()); }
 @EventListener public void auditConfirmed(OrderConfirmedEvent e){ save(e.orderId(),"ORDER_CONFIRMED",e.details()); }
 @EventListener public void auditCancelled(OrderCancelledEvent e){ save(e.orderId(),"ORDER_CANCELLED",e.details()); }
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void notifyCreated(OrderCreatedEvent e){ notifyUser(e.userId(),"Order "+e.orderId()+" placed. Please complete payment."); }
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void notifyConfirmed(OrderConfirmedEvent e){ notifyUser(e.userId(),"Payment successful. Order "+e.orderId()+" confirmed."); }
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void notifyCancelled(OrderCancelledEvent e){ notifyUser(e.userId(),"Order "+e.orderId()+" cancelled. Stock restored."); }
 private void save(Long orderId,String action,String details){
   audit.save(AuditLog.builder().orderId(orderId).action(action).details(details).build()); }
 private void notifyUser(Long userId,String message){ log.info("[notification -> user {}] {}",userId,message); }
}
