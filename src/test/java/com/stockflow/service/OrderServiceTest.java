package com.stockflow.service;
import com.stockflow.dto.OrderDtos.*; import com.stockflow.entity.*; import com.stockflow.exception.*;
import com.stockflow.repository.*; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*; import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal; import java.util.*;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
 @Mock OrderRepository orders; @Mock ProductRepository products;
 @Mock InventoryRepository inventory; @Mock ApplicationEventPublisher events;
 @InjectMocks OrderService service;
 User user=User.builder().id(1L).name("A").email("a@b.com").role(Role.CUSTOMER).build();
 Product product=Product.builder().id(1L).name("Mouse").category("E").price(new BigDecimal("100")).active(true).build();
 Inventory inv(int avail){ return Inventory.builder().id(1L).product(product).availableStock(avail).reservedStock(0).build(); }
 @Test void createOrderReservesStockAndUsesServerPrice(){
  Inventory i=inv(10);
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  when(orders.save(any())).thenAnswer(a->{Order o=a.getArgument(0);o.setId(5L);return o;});
  var r=service.createOrder(user,new CreateOrderRequest(List.of(new OrderItemRequest(1L,2))),null);
  assertEquals(new BigDecimal("200"),r.totalAmount()); assertEquals(8,i.getAvailableStock()); assertEquals(2,i.getReservedStock());
  assertEquals("PENDING",r.orderStatus());
 }
 @Test void insufficientStockRejectedAndStockUnchanged(){
  Inventory i=inv(1);
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  assertThrows(InsufficientStockException.class,
   ()->service.createOrder(user,new CreateOrderRequest(List.of(new OrderItemRequest(1L,2))),null));
  assertEquals(1,i.getAvailableStock()); assertEquals(0,i.getReservedStock());
 }
 @Test void unknownProductRejected(){
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of());
  assertThrows(ProductNotFoundException.class,
   ()->service.createOrder(user,new CreateOrderRequest(List.of(new OrderItemRequest(99L,1))),null));
 }
 @Test void idempotentReplayReturnsExistingOrderWithoutReservingAgain(){
  Order existing=Order.builder().id(7L).user(user).totalAmount(new BigDecimal("100"))
    .orderStatus(OrderStatus.PENDING).items(new ArrayList<>()).build();
  when(orders.findByUserIdAndIdempotencyKey(1L,"key-1")).thenReturn(Optional.of(existing));
  var r=service.createOrder(user,new CreateOrderRequest(List.of(new OrderItemRequest(1L,1))),"key-1");
  assertEquals(7L,r.id()); verify(inventory,never()).findAllByProductIdsForUpdate(any());
 }
 @Test void customerCannotViewAnotherCustomersOrder(){
  User other=User.builder().id(2L).role(Role.CUSTOMER).build();
  Order o=Order.builder().id(1L).user(other).totalAmount(BigDecimal.TEN).orderStatus(OrderStatus.PENDING).items(List.of()).build();
  when(orders.findById(1L)).thenReturn(Optional.of(o));
  assertThrows(ForbiddenException.class,()->service.getOrder(user,1L));
 }
 @Test void adminCanViewAnyOrder(){
  User admin=User.builder().id(9L).role(Role.ADMIN).build();
  Order o=Order.builder().id(1L).user(user).totalAmount(BigDecimal.TEN).orderStatus(OrderStatus.PENDING).items(List.of()).build();
  when(orders.findById(1L)).thenReturn(Optional.of(o));
  assertEquals(1L,service.getOrder(admin,1L).id());
 }
 @Test void cancelRestoresReservedStock(){
  Inventory i=Inventory.builder().product(product).availableStock(8).reservedStock(2).build();
  Order o=Order.builder().id(1L).user(user).totalAmount(new BigDecimal("200")).orderStatus(OrderStatus.PENDING)
    .items(new ArrayList<>(List.of(OrderItem.builder().product(product).quantity(2).build()))).build();
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  var r=service.cancelOrder(user,1L);
  assertEquals("CANCELLED",r.orderStatus()); assertEquals(10,i.getAvailableStock()); assertEquals(0,i.getReservedStock());
 }
 @Test void duplicateCancelRejected(){
  Order o=Order.builder().id(1L).user(user).totalAmount(BigDecimal.TEN).orderStatus(OrderStatus.CANCELLED).items(List.of()).build();
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  assertThrows(InvalidOrderStatusException.class,()->service.cancelOrder(user,1L));
  verify(inventory,never()).findAllByProductIdsForUpdate(any());
 }
 @Test void cancelConfirmedOrderRejected(){
  Order o=Order.builder().id(1L).user(user).totalAmount(BigDecimal.TEN).orderStatus(OrderStatus.CONFIRMED).items(List.of()).build();
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  assertThrows(InvalidOrderStatusException.class,()->service.cancelOrder(user,1L));
 }
}
