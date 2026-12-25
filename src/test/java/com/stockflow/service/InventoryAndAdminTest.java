package com.stockflow.service;
import com.stockflow.entity.*; import com.stockflow.exception.ProductNotFoundException;
import com.stockflow.repository.*; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*; import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal; import java.util.*;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class InventoryAndAdminTest {
 @Mock InventoryRepository inventory; @Mock UserRepository users; @Mock ProductRepository products;
 @Mock OrderRepository orders; @Mock PaymentRepository payments;
 @Test void replenishStock(){
  InventoryService s=new InventoryService(inventory);
  Inventory i=Inventory.builder().availableStock(5).reservedStock(1).build();
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  assertEquals(15,s.adjustStock(1L,10).availableStock());
 }
 @Test void stockCannotGoNegative(){
  InventoryService s=new InventoryService(inventory);
  Inventory i=Inventory.builder().availableStock(5).reservedStock(0).build();
  when(inventory.findAllByProductIdsForUpdate(any())).thenReturn(List.of(i));
  assertThrows(IllegalArgumentException.class,()->s.adjustStock(1L,-10));
  assertEquals(5,i.getAvailableStock());
 }
 @Test void inventoryForUnknownProductThrows(){
  InventoryService s=new InventoryService(inventory);
  when(inventory.findByProductId(99L)).thenReturn(Optional.empty());
  assertThrows(ProductNotFoundException.class,()->s.get(99L));
 }
 @Test void dashboardAggregates(){
  AdminService s=new AdminService(users,products,orders,payments,inventory);
  when(users.countByRole(Role.CUSTOMER)).thenReturn(5L);
  when(products.countByActiveTrue()).thenReturn(30L);
  when(orders.count()).thenReturn(10L);
  when(orders.countByOrderStatus(OrderStatus.CONFIRMED)).thenReturn(6L);
  when(orders.countByOrderStatus(OrderStatus.PENDING)).thenReturn(2L);
  when(orders.countByOrderStatus(OrderStatus.CANCELLED)).thenReturn(1L);
  when(payments.countByPaymentStatus(PaymentStatus.FAILED)).thenReturn(1L);
  when(orders.confirmedRevenue()).thenReturn(new BigDecimal("5000"));
  when(inventory.countByAvailableStockBetween(1,5)).thenReturn(2L);
  when(inventory.countByAvailableStock(0)).thenReturn(1L);
  var d=s.dashboard();
  assertEquals(5,d.totalCustomers()); assertEquals(new BigDecimal("5000"),d.totalConfirmedRevenue());
  assertEquals(1,d.outOfStockProducts());
 }
}
