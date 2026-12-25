package com.stockflow.service;
import com.stockflow.dto.DashboardResponse; import com.stockflow.entity.*;
import com.stockflow.repository.*; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AdminService {
 private final UserRepository users; private final ProductRepository products;
 private final OrderRepository orders; private final PaymentRepository payments; private final InventoryRepository inventory;
 public AdminService(UserRepository users,ProductRepository products,OrderRepository orders,PaymentRepository payments,InventoryRepository inventory){
  this.users=users;this.products=products;this.orders=orders;this.payments=payments;this.inventory=inventory;}
 @Transactional(readOnly=true)
 public DashboardResponse dashboard(){
  return new DashboardResponse(
   users.countByRole(Role.CUSTOMER), products.countByActiveTrue(), orders.count(),
   orders.countByOrderStatus(OrderStatus.CONFIRMED), orders.countByOrderStatus(OrderStatus.PENDING),
   orders.countByOrderStatus(OrderStatus.CANCELLED), payments.countByPaymentStatus(PaymentStatus.FAILED),
   orders.confirmedRevenue(),
   inventory.countByAvailableStockBetween(1,5), inventory.countByAvailableStock(0));
 }
}
