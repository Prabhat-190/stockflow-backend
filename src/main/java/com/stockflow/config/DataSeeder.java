package com.stockflow.config;
import com.stockflow.entity.*; import com.stockflow.repository.*;
import org.slf4j.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component; import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal; import java.util.List;
/** Development-only seed data. Enabled with SEED_ENABLED=true (dev profile / docker compose).
    Credentials come from env vars; defaults are for local demo only - never use in production. */
@Component
public class DataSeeder implements CommandLineRunner {
 private static final Logger log=LoggerFactory.getLogger(DataSeeder.class);
 private final UserRepository users; private final ProductRepository products;
 private final InventoryRepository inventory; private final PasswordEncoder encoder;
 private final boolean enabled; private final String adminEmail,adminPassword,customerPassword;
 public DataSeeder(UserRepository users,ProductRepository products,InventoryRepository inventory,PasswordEncoder encoder,
   @Value("${stockflow.seed.enabled:false}")boolean enabled,
   @Value("${stockflow.seed.admin-email}")String adminEmail,
   @Value("${stockflow.seed.admin-password}")String adminPassword,
   @Value("${stockflow.seed.customer-password}")String customerPassword){
  this.users=users;this.products=products;this.inventory=inventory;this.encoder=encoder;
  this.enabled=enabled;this.adminEmail=adminEmail;this.adminPassword=adminPassword;this.customerPassword=customerPassword;}
 @Override @Transactional public void run(String... args){
  if(!enabled||users.count()>0) return;
  users.save(User.builder().name("StockFlow Admin").email(adminEmail).password(encoder.encode(adminPassword)).role(Role.ADMIN).build());
  for(int i=1;i<=5;i++)
   users.save(User.builder().name("Demo Customer "+i).email("customer"+i+"@stockflow.dev")
     .password(encoder.encode(customerPassword)).role(Role.CUSTOMER).build());
  record Seed(String name,String cat,String price,int stock){}
  List<Seed> seeds=List.of(
   new Seed("Wireless Mouse","Electronics","899",120),new Seed("Mechanical Keyboard","Electronics","3499",60),
   new Seed("USB-C Hub","Electronics","1999",45),new Seed("Noise Cancelling Headphones","Electronics","5999",30),
   new Seed("Smart Watch","Electronics","8999",25),new Seed("Bluetooth Speaker","Electronics","2499",40),
   new Seed("Laptop Stand","Accessories","1299",80),new Seed("Phone Case","Accessories","499",200),
   new Seed("Charging Cable 1m","Accessories","299",300),new Seed("Power Bank 20000mAh","Accessories","1599",70),
   new Seed("Cotton T-Shirt","Clothing","799",150),new Seed("Denim Jacket","Clothing","2199",35),
   new Seed("Running Shoes","Clothing","3299",50),new Seed("Hoodie","Clothing","1499",65),
   new Seed("Java Programming Book","Books","699",90),new Seed("Spring Boot in Action","Books","1199",40),
   new Seed("Data Structures Handbook","Books","899",55),new Seed("System Design Primer","Books","999",3),
   new Seed("Yoga Mat","Fitness","999",75),new Seed("Dumbbell Set 10kg","Fitness","1899",20),
   new Seed("Resistance Bands","Fitness","599",110),new Seed("Water Bottle 1L","Fitness","449",180),
   new Seed("Desk Lamp","Home","1099",42),new Seed("Ceramic Mug Set","Home","749",95),
   new Seed("Air Fryer","Home","6499",15),new Seed("Bedsheet Set","Home","1299",60),
   new Seed("Board Game","Games","899",38),new Seed("Chess Set","Games","1199",22),
   new Seed("Limited Edition Sneakers","Clothing","9999",1),new Seed("Sold Out Gadget","Electronics","4999",0));
  for(Seed s:seeds){
   Product p=products.save(Product.builder().name(s.name()).description(s.name()+" - demo product")
     .category(s.cat()).price(new BigDecimal(s.price())).active(true).build());
   inventory.save(Inventory.builder().product(p).availableStock(s.stock()).reservedStock(0).build());
  }
  log.info("Seeded 1 admin, 5 customers, {} products (dev only)",seeds.size());
 }
}
