package com.stockflow.entity;
import jakarta.persistence.*; import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Entity @Table(name="products", indexes={@Index(name="idx_products_category",columnList="category"),@Index(name="idx_products_name",columnList="name")})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(length=1000) private String description;
 @Column(nullable=false) private String category;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
 @Builder.Default @Column(nullable=false) private boolean active=true;
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 @Column(nullable=false) private LocalDateTime updatedAt;
 @PrePersist void prePersist(){ createdAt=updatedAt=LocalDateTime.now(); }
 @PreUpdate void preUpdate(){ updatedAt=LocalDateTime.now(); }
}
