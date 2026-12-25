package com.stockflow.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDateTime;
@Entity @Table(name="audit_logs", indexes=@Index(name="idx_audit_order",columnList="order_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="order_id") private Long orderId;
 @Column(nullable=false) private String action;
 @Column(length=1000) private String details;
 @Column(nullable=false,updatable=false) private LocalDateTime createdAt;
 @PrePersist void prePersist(){ createdAt=LocalDateTime.now(); }
}
