package com.stockflow.integration;
import com.stockflow.dto.*; import com.stockflow.dto.OrderDtos.*; import com.stockflow.dto.PaymentDtos.PaymentRequest;
import com.stockflow.entity.*; import com.stockflow.exception.*; import com.stockflow.repository.*;
import com.stockflow.service.*; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal; import java.util.*; import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;
class ConcurrencyIntegrationTest extends AbstractIntegrationTest {
 @Autowired OrderService orderService; @Autowired PaymentService paymentService;
 @Autowired UserRepository users; @Autowired ProductRepository products;
 @Autowired InventoryRepository inventory; @Autowired OrderRepository orders;
 @Autowired PaymentRepository payments; @Autowired AuditLogRepository audit;
 User customer; Product product;
 @BeforeEach void setup(){
  payments.deleteAll(); audit.deleteAll(); orders.deleteAll(); inventory.deleteAll(); products.deleteAll(); users.deleteAll();
  customer=users.save(User.builder().name("C").email("c@test.dev").password("x").role(Role.CUSTOMER).build());
  product=products.save(Product.builder().name("Limited").category("E").price(new BigDecimal("100")).active(true).build());
 }
 void setStock(int n){ inventory.save(Inventory.builder().product(product).availableStock(n).reservedStock(0).build()); }
 CreateOrderRequest one(){ return new CreateOrderRequest(List.of(new OrderItemRequest(product.getId(),1))); }

 @Test void stockOneTwoBuyersExactlyOneWins() throws Exception {
  setStock(1);
  var pool=Executors.newFixedThreadPool(2); var latch=new CountDownLatch(1);
  AtomicInteger success=new AtomicInteger(), outOfStock=new AtomicInteger();
  List<Future<?>> futures=new ArrayList<>();
  for(int i=0;i<2;i++) futures.add(pool.submit(()->{
   latch.await();
   try{ orderService.createOrder(customer,one(),null); success.incrementAndGet(); }
   catch(InsufficientStockException e){ outOfStock.incrementAndGet(); }
   return null; }));
  latch.countDown();
  for(var f:futures) f.get(30,TimeUnit.SECONDS);
  pool.shutdown();
  assertEquals(1,success.get()); assertEquals(1,outOfStock.get());
  var inv=inventory.findByProductId(product.getId()).orElseThrow();
  assertEquals(0,inv.getAvailableStock()); assertEquals(1,inv.getReservedStock());
 }

 @Test void stockTenFiftyBuyersExactlyTenWin() throws Exception {
  setStock(10);
  var pool=Executors.newFixedThreadPool(25); var latch=new CountDownLatch(1);
  AtomicInteger success=new AtomicInteger(), outOfStock=new AtomicInteger();
  List<Future<?>> futures=new ArrayList<>();
  for(int i=0;i<50;i++) futures.add(pool.submit(()->{
   latch.await();
   try{ orderService.createOrder(customer,one(),null); success.incrementAndGet(); }
   catch(InsufficientStockException e){ outOfStock.incrementAndGet(); }
   return null; }));
  latch.countDown();
  for(var f:futures) f.get(60,TimeUnit.SECONDS);
  pool.shutdown();
  assertEquals(10,success.get()); assertEquals(40,outOfStock.get());
  var inv=inventory.findByProductId(product.getId()).orElseThrow();
  assertEquals(0,inv.getAvailableStock()); assertEquals(10,inv.getReservedStock());
  assertEquals(10,orders.count());
 }

 @Test void multiProductOrderRollsBackWhenOneItemOutOfStock(){
  setStock(5);
  Product other=products.save(Product.builder().name("Other").category("E").price(new BigDecimal("50")).active(true).build());
  inventory.save(Inventory.builder().product(other).availableStock(0).reservedStock(0).build());
  var req=new CreateOrderRequest(List.of(
    new OrderItemRequest(product.getId(),2), new OrderItemRequest(other.getId(),1)));
  assertThrows(InsufficientStockException.class,()->orderService.createOrder(customer,req,null));
  var inv=inventory.findByProductId(product.getId()).orElseThrow();
  assertEquals(5,inv.getAvailableStock()); assertEquals(0,inv.getReservedStock()); // rollback: nothing reserved
  assertEquals(0,orders.count());
 }

 @Test void multiProductOrderSuccess(){
  setStock(5);
  Product other=products.save(Product.builder().name("Other").category("E").price(new BigDecimal("50")).active(true).build());
  inventory.save(Inventory.builder().product(other).availableStock(5).reservedStock(0).build());
  var req=new CreateOrderRequest(List.of(
    new OrderItemRequest(product.getId(),2), new OrderItemRequest(other.getId(),3)));
  var r=orderService.createOrder(customer,req,null);
  assertEquals(new BigDecimal("350.00"),r.totalAmount());
  assertEquals(3,inventory.findByProductId(product.getId()).orElseThrow().getAvailableStock());
  assertEquals(2,inventory.findByProductId(other.getId()).orElseThrow().getAvailableStock());
 }

 @Test void simultaneousPaymentAndCancellationOnlyOneWins() throws Exception {
  setStock(10);
  var order=orderService.createOrder(customer,new CreateOrderRequest(List.of(new OrderItemRequest(product.getId(),2))),null);
  var pool=Executors.newFixedThreadPool(2); var latch=new CountDownLatch(1);
  AtomicInteger success=new AtomicInteger(), rejected=new AtomicInteger();
  var f1=pool.submit(()->{ latch.await();
   try{ paymentService.pay(customer,new PaymentRequest(order.id(),true)); success.incrementAndGet(); }
   catch(InvalidOrderStatusException e){ rejected.incrementAndGet(); } return null; });
  var f2=pool.submit(()->{ latch.await();
   try{ orderService.cancelOrder(customer,order.id()); success.incrementAndGet(); }
   catch(InvalidOrderStatusException e){ rejected.incrementAndGet(); } return null; });
  latch.countDown(); f1.get(30,TimeUnit.SECONDS); f2.get(30,TimeUnit.SECONDS); pool.shutdown();
  assertEquals(1,success.get()); assertEquals(1,rejected.get());
  var inv=inventory.findByProductId(product.getId()).orElseThrow();
  assertEquals(0,inv.getReservedStock());
  var finalOrder=orders.findById(order.id()).orElseThrow();
  if(finalOrder.getOrderStatus()==OrderStatus.CONFIRMED) assertEquals(8,inv.getAvailableStock());
  else { assertEquals(OrderStatus.CANCELLED,finalOrder.getOrderStatus()); assertEquals(10,inv.getAvailableStock()); }
 }

 @Test void auditLogWrittenWithOrderTransaction(){
  setStock(5);
  var order=orderService.createOrder(customer,one(),null);
  var logs=audit.findByOrderIdOrderByCreatedAtAsc(order.id());
  assertEquals(1,logs.size()); assertEquals("ORDER_CREATED",logs.get(0).getAction());
 }
}
