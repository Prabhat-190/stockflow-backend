package com.stockflow.repository;
import com.stockflow.entity.Product; import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param; import java.math.BigDecimal;
public interface ProductRepository extends JpaRepository<Product,Long>{
 // cast(...) on nullable params: without it PostgreSQL cannot infer the type of a null
 // parameter inside lower()/concat() and fails with "function lower(bytea) does not exist".
 @Query("select p from Product p where p.active=true and (:name is null or lower(p.name) like lower(concat('%',cast(:name as string),'%'))) "+
        "and (:category is null or lower(p.category)=lower(cast(:category as string))) and (:min is null or p.price>=:min) and (:max is null or p.price<=:max)")
 Page<Product> search(@Param("name")String name,@Param("category")String category,@Param("min")BigDecimal min,@Param("max")BigDecimal max,Pageable pageable);
 long countByActiveTrue();
}
