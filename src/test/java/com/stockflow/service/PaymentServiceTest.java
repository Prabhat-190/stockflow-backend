package com.stockflow.service;
import com.stockflow.dto.PaymentDtos.*; import com.stockflow.entity.*; import com.stockflow.exception.*;
import com.stockflow.repository.*; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*; import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal; import java.util.*;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
 @Mock OrderRepository orders; @Mock PaymentRepository payments;
 @Mock InventoryRepository inventory; @Mock ApplicationEventPublisher events;
 @InjectMocks PaymentService service;
 User user=User.builder().id(1L).role(Role.CUSTOMER).build();
 Product product=Product.builder().id(1L).name("Mouse").price(new BigDecimal("100")).active(true).build();
 Order order(OrderStatus s){ return Order.builder().id(1L).user(user).totalAmount(new BigDecimal("200"))
   .orderStatus(s).items(new ArrayList<>(List.of(OrderItem.builder().product(product).quantity(2).build()))).build(); }
 @Test void paymentSuccessConfirmsAndConsumesReservedStock(){
  Order o=order(OrderStatus.PENDING);
  Inventory i=Inventory.builder().product(product).availableStock(8).reservedStock(2).build();
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  when(payments.save(any())).thenAnswer(a->{Payment p=a.getArgument(0);p.setId(3L);return p;});
  var r=service.pay(user,new PaymentRequest(1L,true));
  assertEquals("SUCCESS",r.paymentStatus()); assertEquals(OrderStatus.CONFIRMED,o.getOrderStatus());
  assertEquals(8,i.getAvailableStock()); assertEquals(0,i.getReservedStock()); // available NOT deducted twice
 }
 @Test void paymentFailureRestoresStock(){
  Order o=order(OrderStatus.PENDING);
  Inventory i=Inventory.builder().product(product).availableStock(8).reservedStock(2).build();
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  when(payments.save(any())).thenAnswer(a->a.getArgument(0));
  var r=service.pay(user,new PaymentRequest(1L,false));
  assertEquals("FAILED",r.paymentStatus()); assertEquals(OrderStatus.PAYMENT_FAILED,o.getOrderStatus());
  assertEquals(10,i.getAvailableStock()); assertEquals(0,i.getReservedStock());
 }
 @Test void duplicatePaymentRejected(){
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(order(OrderStatus.CONFIRMED)));
  assertThrows(InvalidOrderStatusException.class,()->service.pay(user,new PaymentRequest(1L,true)));
 }
 @Test void payingCancelledOrderRejected(){
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(order(OrderStatus.CANCELLED)));
  assertThrows(InvalidOrderStatusException.class,()->service.pay(user,new PaymentRequest(1L,true)));
 }
 @Test void cannotPayAnotherCustomersOrder(){
  User other=User.builder().id(2L).role(Role.CUSTOMER).build();
  Order o=order(OrderStatus.PENDING); o.setUser(other);
  when(orders.findByIdForUpdate(1L)).thenReturn(Optional.of(o));
  assertThrows(ForbiddenException.class,()->service.pay(user,new PaymentRequest(1L,true)));
 }
}
