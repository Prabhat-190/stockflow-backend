package com.stockflow.service;
import com.stockflow.dto.ProductDtos.*; import com.stockflow.entity.*; import com.stockflow.exception.ProductNotFoundException;
import com.stockflow.repository.*; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*; import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal; import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
 @Mock ProductRepository products; @Mock InventoryRepository inventory;
 @InjectMocks ProductService service;
 Product product(){ return Product.builder().id(1L).name("Mouse").category("Electronics")
   .price(new BigDecimal("899")).active(true).build(); }
 @Test void createAlsoCreatesInventory(){
  when(products.save(any())).thenAnswer(i->{Product p=i.getArgument(0);p.setId(1L);return p;});
  var r=service.create(new ProductRequest("Mouse","d","Electronics",new BigDecimal("899"),10));
  assertEquals(10,r.availableStock());
  verify(inventory).save(argThat(i->i.getAvailableStock()==10&&i.getReservedStock()==0));
 }
 @Test void getMissingProductThrows(){
  when(products.findById(99L)).thenReturn(Optional.empty());
  assertThrows(ProductNotFoundException.class,()->service.getById(99L));
 }
 @Test void getSoftDeletedProductThrows(){
  Product p=product(); p.setActive(false);
  when(products.findById(1L)).thenReturn(Optional.of(p));
  assertThrows(ProductNotFoundException.class,()->service.getById(1L));
 }
 @Test void updateChangesFields(){
  when(products.findById(1L)).thenReturn(Optional.of(product()));
  when(inventory.findByProductId(1L)).thenReturn(Optional.of(Inventory.builder().availableStock(5).build()));
  var r=service.update(1L,new ProductRequest("Keyboard","d","Electronics",new BigDecimal("1999"),null));
  assertEquals("Keyboard",r.name()); assertEquals(new BigDecimal("1999"),r.price());
 }
 @Test void deleteIsSoftDelete(){
  Product p=product(); when(products.findById(1L)).thenReturn(Optional.of(p));
  service.delete(1L); assertFalse(p.isActive()); verify(products).save(p);
 }
}
