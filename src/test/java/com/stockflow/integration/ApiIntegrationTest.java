package com.stockflow.integration;
import com.fasterxml.jackson.databind.*; import com.stockflow.entity.*; import com.stockflow.repository.*;
import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc; import java.math.BigDecimal;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@AutoConfigureMockMvc
class ApiIntegrationTest extends AbstractIntegrationTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json;
 @Autowired UserRepository users; @Autowired ProductRepository products;
 @Autowired InventoryRepository inventory; @Autowired OrderRepository orders;
 @Autowired PaymentRepository payments; @Autowired AuditLogRepository audit;
 @Autowired PasswordEncoder encoder;
 Long productId;
 @BeforeEach void setup(){
  payments.deleteAll(); audit.deleteAll(); orders.deleteAll(); inventory.deleteAll(); products.deleteAll(); users.deleteAll();
  users.save(User.builder().name("Admin").email("admin@test.dev").password(encoder.encode("Admin@123")).role(Role.ADMIN).build());
  Product p=products.save(Product.builder().name("Mouse").category("Electronics").price(new BigDecimal("899")).active(true).build());
  productId=p.getId();
  inventory.save(Inventory.builder().product(p).availableStock(10).reservedStock(0).build());
 }
 String registerAndGetToken() throws Exception {
  String body=mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
    .content("{\"name\":\"C\",\"email\":\"c@test.dev\",\"password\":\"Customer@123\"}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CUSTOMER"))
   .andReturn().getResponse().getContentAsString();
  return json.readTree(body).get("token").asText();
 }
 String adminToken() throws Exception {
  String body=mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
    .content("{\"email\":\"admin@test.dev\",\"password\":\"Admin@123\"}"))
   .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  return json.readTree(body).get("token").asText();
 }
 @Test void fullCustomerFlowRegisterOrderPay() throws Exception {
  String token=registerAndGetToken();
  String orderBody=mvc.perform(post("/api/orders").header("Authorization","Bearer "+token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"items\":[{\"productId\":"+productId+",\"quantity\":2}]}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.orderStatus").value("PENDING"))
   .andExpect(jsonPath("$.totalAmount").value(1798.00))
   .andReturn().getResponse().getContentAsString();
  long orderId=json.readTree(orderBody).get("id").asLong();
  mvc.perform(post("/api/payments").header("Authorization","Bearer "+token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"orderId\":"+orderId+",\"simulateSuccess\":true}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
  mvc.perform(get("/api/orders/"+orderId).header("Authorization","Bearer "+token))
   .andExpect(status().isOk()).andExpect(jsonPath("$.orderStatus").value("CONFIRMED"));
 }
 @Test void unauthenticatedOrderRejected() throws Exception {
  mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
    .content("{\"items\":[{\"productId\":"+productId+",\"quantity\":1}]}"))
   .andExpect(status().isUnauthorized());
 }
 @Test void customerCannotCreateProductOrViewDashboard() throws Exception {
  String token=registerAndGetToken();
  mvc.perform(post("/api/products").header("Authorization","Bearer "+token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"name\":\"X\",\"category\":\"E\",\"price\":10,\"initialStock\":1}"))
   .andExpect(status().isForbidden());
  mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+token))
   .andExpect(status().isForbidden());
 }
 @Test void adminDashboardWorks() throws Exception {
  mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+adminToken()))
   .andExpect(status().isOk()).andExpect(jsonPath("$.totalProducts").value(1));
 }
 @Test void publicProductListAndValidationError() throws Exception {
  mvc.perform(get("/api/products")).andExpect(status().isOk())
   .andExpect(jsonPath("$.content[0].name").value("Mouse"));
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
    .content("{\"name\":\"\",\"email\":\"bad\",\"password\":\"short\"}"))
   .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
 }
 @Test void duplicateEmailConflict() throws Exception {
  registerAndGetToken();
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
    .content("{\"name\":\"C2\",\"email\":\"c@test.dev\",\"password\":\"Customer@123\"}"))
   .andExpect(status().isConflict());
 }
 @Test void outOfStockReturns409() throws Exception {
  String token=registerAndGetToken();
  mvc.perform(post("/api/orders").header("Authorization","Bearer "+token)
    .contentType(MediaType.APPLICATION_JSON)
    .content("{\"items\":[{\"productId\":"+productId+",\"quantity\":999}]}"))
   .andExpect(status().isConflict());
 }
}
