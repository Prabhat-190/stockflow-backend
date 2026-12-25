package com.stockflow.service;
import com.stockflow.dto.PaymentDtos.*; import com.stockflow.entity.*; import com.stockflow.event.OrderConfirmedEvent;
import com.stockflow.exception.*; import com.stockflow.repository.*;
import org.slf4j.*; import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.util.*; import java.util.stream.Collectors;
@Service
public class PaymentService {
 private static final Logger log=LoggerFactory.getLogger(PaymentService.class);
 private final OrderRepository orders; private final PaymentRepository payments;
 private final InventoryRepository inventory; private final ApplicationEventPublisher events;
 public PaymentService(OrderRepository orders,PaymentRepository payments,InventoryRepository inventory,ApplicationEventPublisher events){
  this.orders=orders;this.payments=payments;this.inventory=inventory;this.events=events;}

 /**
  * Mock payment. The order row is locked first, so duplicate payment clicks and a
  * simultaneous cancellation serialise: whoever commits first wins, the other then
  * sees a non-PENDING status and is rejected. payments.order_id is also UNIQUE in DB.
  * Success: reserved stock is consumed (available was already reduced at order time).
  * Failure: reserved stock goes back to available.
  */
 @Transactional
 public PaymentResponse pay(User user,PaymentRequest req){
  Order o=orders.findByIdForUpdate(req.orderId())
    .orElseThrow(()->new OrderNotFoundException("Order not found: "+req.orderId()));
  OrderService.assertCanView(user,o);
  if(o.getOrderStatus()!=OrderStatus.PENDING)
    throw new InvalidOrderStatusException("Payment not allowed. Order status="+o.getOrderStatus());
  List<Long> ids=o.getItems().stream().map(i->i.getProduct().getId()).sorted().toList();
  Map<Long,Inventory> byProduct=inventory.findAllByProductIdsForUpdate(ids).stream()
    .collect(Collectors.toMap(i->i.getProduct().getId(),i->i));
  for(OrderItem item:o.getItems()){
   Inventory inv=byProduct.get(item.getProduct().getId());
   inv.setReservedStock(inv.getReservedStock()-item.getQuantity());
   if(!req.simulateSuccess()) inv.setAvailableStock(inv.getAvailableStock()+item.getQuantity());
  }
  o.setOrderStatus(req.simulateSuccess()?OrderStatus.CONFIRMED:OrderStatus.PAYMENT_FAILED);
  orders.save(o);
  Payment p=payments.save(Payment.builder().order(o).amount(o.getTotalAmount())
    .paymentStatus(req.simulateSuccess()?PaymentStatus.SUCCESS:PaymentStatus.FAILED)
    .transactionReference("TXN-"+UUID.randomUUID()).build());
  log.info("Payment {} orderId={} amount={}",p.getPaymentStatus(),o.getId(),p.getAmount());
  if(req.simulateSuccess())
    events.publishEvent(new OrderConfirmedEvent(o.getId(),o.getUser().getId(),"txn="+p.getTransactionReference()));
  return toResponse(p);
 }
 @Transactional(readOnly=true)
 public PaymentResponse getByOrder(User user,Long orderId){
  Order o=orders.findById(orderId).orElseThrow(()->new OrderNotFoundException("Order not found: "+orderId));
  OrderService.assertCanView(user,o);
  Payment p=payments.findByOrderId(orderId)
    .orElseThrow(()->new OrderNotFoundException("No payment found for order: "+orderId));
  return toResponse(p);
 }
 static PaymentResponse toResponse(Payment p){
  return new PaymentResponse(p.getId(),p.getOrder().getId(),p.getAmount(),p.getPaymentStatus().name(),
    p.getTransactionReference(),p.getCreatedAt());
 }
}
