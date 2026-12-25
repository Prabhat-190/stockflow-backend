package com.stockflow.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.*;
@Entity @Table(name="orders", indexes={@Index(name="idx_orders_user",columnList="user_id"),@Index(name="idx_orders_status",columnList="order_status")},
 uniqueConstraints=@UniqueConstraint(name="uq_orders_user_idempotency",columnNames={"user_id","idempotency_key"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Order {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal totalAmount;
 @Enumerated(EnumType.STRING) @Column(name="order_status",nullable=false) private OrderStatus orderStatus;
 @Column(name="idempotency_key") private String idempotencyKey;
 @Builder.Default @OneToMany(mappedBy="order",cascade=CascadeType.ALL,orphanRemoval=true) private List<OrderItem> items=new ArrayList<>();
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 @Column(nullable=false) private LocalDateTime updatedAt;
 @PrePersist void prePersist(){ createdAt=updatedAt=LocalDateTime.now(); }
 @PreUpdate void preUpdate(){ updatedAt=LocalDateTime.now(); }
}
