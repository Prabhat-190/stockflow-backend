package com.stockflow.service;
import com.stockflow.dto.*; import com.stockflow.dto.OrderDtos.*; import com.stockflow.entity.*;
import com.stockflow.event.*; import com.stockflow.exception.*; import com.stockflow.repository.*;
import org.slf4j.*; import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.util.*; import java.util.stream.Collectors;
@Service
public class OrderService {
 private static final Logger log=LoggerFactory.getLogger(OrderService.class);
 private final OrderRepository orders; private final ProductRepository products;
 private final InventoryRepository inventory; private final ApplicationEventPublisher events;
 public OrderService(OrderRepository orders,ProductRepository products,InventoryRepository inventory,ApplicationEventPublisher events){
  this.orders=orders;this.products=products;this.inventory=inventory;this.events=events;}

 /**
  * Order placement in ONE transaction:
  * 1) merge duplicate product lines, sort by product id (consistent lock order = fewer deadlocks)
  * 2) SELECT ... FOR UPDATE on inventory rows (pessimistic lock) - concurrent buyers queue here
  * 3) check stock, reserve it (available -> reserved), price from DB (never from client)
  * 4) save order + items. Any exception rolls everything back, stock included.
  * Optional Idempotency-Key: a retried request returns the original order instead of reserving twice.
  */
 @Transactional
 public OrderResponse createOrder(User user,CreateOrderRequest req,String idempotencyKey){
  if(idempotencyKey!=null&&!idempotencyKey.isBlank()){
   var existing=orders.findByUserIdAndIdempotencyKey(user.getId(),idempotencyKey);
   if(existing.isPresent()){ log.info("Idempotent replay: returning order id={}",existing.get().getId()); return toResponse(existing.get()); }
  }
  Map<Long,Integer> qtyByProduct=new TreeMap<>();
  for(var item:req.items()) qtyByProduct.merge(item.productId(),item.quantity(),Integer::sum);

  List<Inventory> locked=inventory.findAllByProductIdsForUpdate(qtyByProduct.keySet());
  if(locked.size()!=qtyByProduct.size()){
   Set<Long> found=locked.stream().map(i->i.getProduct().getId()).collect(Collectors.toSet());
   Long missing=qtyByProduct.keySet().stream().filter(id->!found.contains(id)).findFirst().orElse(null);
   throw new ProductNotFoundException("Product not found: "+missing);
  }
  Order order=Order.builder().user(user).orderStatus(OrderStatus.PENDING)
    .totalAmount(BigDecimal.ZERO).idempotencyKey(blankToNull(idempotencyKey)).build();
  BigDecimal total=BigDecimal.ZERO;
  for(Inventory inv:locked){ // already in product-id order from the query
   Product p=inv.getProduct();
   if(!p.isActive()) throw new ProductNotFoundException("Product not found: "+p.getId());
   int qty=qtyByProduct.get(p.getId());
   if(inv.getAvailableStock()<qty)
     throw new InsufficientStockException("Insufficient stock for product "+p.getId()+" ("+p.getName()+"). Available="+inv.getAvailableStock()+", requested="+qty);
   inv.setAvailableStock(inv.getAvailableStock()-qty);
   inv.setReservedStock(inv.getReservedStock()+qty);
   BigDecimal subtotal=p.getPrice().multiply(BigDecimal.valueOf(qty));
   total=total.add(subtotal);
   order.getItems().add(OrderItem.builder().order(order).product(p).quantity(qty)
     .priceAtPurchase(p.getPrice()).subtotal(subtotal).build());
  }
  order.setTotalAmount(total);
  Order saved=orders.save(order);
  log.info("Order created id={} userId={} total={}",saved.getId(),user.getId(),total);
  events.publishEvent(new OrderCreatedEvent(saved.getId(),user.getId(),"total="+total));
  return toResponse(saved);
 }

 @Transactional(readOnly=true)
 public OrderResponse getOrder(User user,Long orderId){
  Order o=orders.findById(orderId).orElseThrow(()->new OrderNotFoundException("Order not found: "+orderId));
  assertCanView(user,o); return toResponse(o);
 }
 @Transactional(readOnly=true)
 public PageResponse<OrderResponse> myOrders(User user,Pageable pageable){
  return PageResponse.of(orders.findByUserIdOrderByCreatedAtDesc(user.getId(),pageable),OrderService::toResponse);
 }
 @Transactional(readOnly=true)
 public PageResponse<OrderResponse> allOrders(Pageable pageable){
  return PageResponse.of(orders.findAll(pageable),OrderService::toResponse);
 }

 /**
  * Cancellation locks the ORDER row first (same lock payment takes), so cancel and pay
  * can never modify one order at the same time. Only PENDING can cancel, and the status
  * change happens in the same transaction as the stock restore, so a repeated cancel
  * sees CANCELLED and restores nothing a second time.
  */
 @Transactional
 public OrderResponse cancelOrder(User user,Long orderId){
  Order o=orders.findByIdForUpdate(orderId).orElseThrow(()->new OrderNotFoundException("Order not found: "+orderId));
  assertCanView(user,o);
  if(o.getOrderStatus()!=OrderStatus.PENDING)
    throw new InvalidOrderStatusException("Only PENDING orders can be cancelled. Current status="+o.getOrderStatus());
  restoreReservedStock(o);
  o.setOrderStatus(OrderStatus.CANCELLED); orders.save(o);
  log.info("Order cancelled id={} stock restored",orderId);
  events.publishEvent(new OrderCancelledEvent(o.getId(),o.getUser().getId(),"cancelled by user "+user.getId()));
  return toResponse(o);
 }

 /** reserved -> available, locking inventory in product-id order. Caller must hold the order lock. */
 void restoreReservedStock(Order o){
  List<Long> ids=o.getItems().stream().map(i->i.getProduct().getId()).sorted().toList();
  Map<Long,Inventory> byProduct=inventory.findAllByProductIdsForUpdate(ids).stream()
    .collect(Collectors.toMap(i->i.getProduct().getId(),i->i));
  for(OrderItem item:o.getItems()){
   Inventory inv=byProduct.get(item.getProduct().getId());
   inv.setReservedStock(inv.getReservedStock()-item.getQuantity());
   inv.setAvailableStock(inv.getAvailableStock()+item.getQuantity());
  }
 }
 static void assertCanView(User user,Order o){
  if(user.getRole()!=Role.ADMIN&&!o.getUser().getId().equals(user.getId()))
    throw new ForbiddenException("You can only access your own orders");
 }
 private static String blankToNull(String s){ return s==null||s.isBlank()?null:s; }
 static OrderResponse toResponse(Order o){
  return new OrderResponse(o.getId(),o.getUser().getId(),o.getTotalAmount(),o.getOrderStatus().name(),
   o.getItems().stream().map(i->new OrderItemResponse(i.getProduct().getId(),i.getProduct().getName(),
     i.getQuantity(),i.getPriceAtPurchase(),i.getSubtotal())).toList(),o.getCreatedAt());
 }
}
