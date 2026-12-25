package com.stockflow.security;
import com.stockflow.entity.*; import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class JwtServiceTest {
 JwtService jwt=new JwtService("test-secret-key-at-least-32-characters-long",3600000);
 @Test void tokenRoundTrip(){
  User u=User.builder().id(1L).email("a@b.com").role(Role.CUSTOMER).build();
  String t=jwt.generateToken(u);
  assertTrue(jwt.isValid(t)); assertEquals("a@b.com",jwt.extractEmail(t));
 }
 @Test void tamperedTokenInvalid(){ assertFalse(jwt.isValid("not.a.token")); }
 @Test void shortSecretRejected(){ assertThrows(IllegalStateException.class,()->new JwtService("short",1000)); }
}
