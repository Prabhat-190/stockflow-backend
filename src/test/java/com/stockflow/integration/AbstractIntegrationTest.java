package com.stockflow.integration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.testcontainers.containers.PostgreSQLContainer;
/**
 * Real PostgreSQL for integration tests: Testcontainers normally (CI/local Docker),
 * or an existing database when TEST_DB_URL/TEST_DB_USERNAME/TEST_DB_PASSWORD are set.
 */
@SpringBootTest @ActiveProfiles("test")
public abstract class AbstractIntegrationTest {
 static final PostgreSQLContainer<?> POSTGRES;
 static {
  if(System.getenv("TEST_DB_URL")==null){
   POSTGRES=new PostgreSQLContainer<>("postgres:16-alpine");
   POSTGRES.start();
  } else POSTGRES=null;
 }
 @DynamicPropertySource static void props(DynamicPropertyRegistry r){
  if(POSTGRES!=null){
   r.add("spring.datasource.url",POSTGRES::getJdbcUrl);
   r.add("spring.datasource.username",POSTGRES::getUsername);
   r.add("spring.datasource.password",POSTGRES::getPassword);
  } else {
   r.add("spring.datasource.url",()->System.getenv("TEST_DB_URL"));
   r.add("spring.datasource.username",()->System.getenv().getOrDefault("TEST_DB_USERNAME","stockflow"));
   r.add("spring.datasource.password",()->System.getenv().getOrDefault("TEST_DB_PASSWORD","stockflow"));
  }
 }
}
