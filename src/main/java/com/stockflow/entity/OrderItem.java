package com.stockflow.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal;
@Entity @Table(name="order_items", indexes=@Index(name="idx_order_items_order",columnList="order_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
 @Column(nullable=false,columnDefinition="int check (quantity > 0)") private int quantity;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal priceAtPurchase;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal subtotal;
}
