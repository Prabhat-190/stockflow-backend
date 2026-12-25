package com.stockflow.security;
import com.stockflow.entity.User; import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets; import java.util.Date;
@Service
public class JwtService {
 private final SecretKey key; private final long expirationMs;
 public JwtService(@Value("${stockflow.jwt.secret}")String secret,@Value("${stockflow.jwt.expiration-ms}")long expirationMs){
   if(secret==null||secret.length()<32) throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
   this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.expirationMs=expirationMs;}
 public String generateToken(User u){
   Date now=new Date();
   return Jwts.builder().subject(u.getEmail()).claim("userId",u.getId()).claim("role",u.getRole().name())
     .issuedAt(now).expiration(new Date(now.getTime()+expirationMs)).signWith(key).compact();}
 public String extractEmail(String token){ return parse(token).getSubject(); }
 public boolean isValid(String token){ try{ parse(token); return true;}catch(JwtException|IllegalArgumentException e){ return false;} }
 private Claims parse(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload(); }
}
