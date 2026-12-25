package com.stockflow.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDateTime;
@Entity @Table(name="inventory", uniqueConstraints=@UniqueConstraint(columnNames="product_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Inventory {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) private Product product;
 @Column(nullable=false,columnDefinition="int check (available_stock >= 0)") private int availableStock;
 @Column(nullable=false,columnDefinition="int check (reserved_stock >= 0)") private int reservedStock;
 @Column(nullable=false) private LocalDateTime updatedAt;
 @PrePersist @PreUpdate void touch(){ updatedAt=LocalDateTime.now(); }
}
