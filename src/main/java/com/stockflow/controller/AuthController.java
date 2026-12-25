package com.stockflow.controller;
import com.stockflow.dto.AuthDtos.*; import com.stockflow.service.AuthService;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid; import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth") @Tag(name="Auth")
public class AuthController {
 private final AuthService auth; public AuthController(AuthService auth){this.auth=auth;}
 @Operation(summary="Register (always CUSTOMER role)")
 @PostMapping("/register") ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest r){
  return ResponseEntity.status(HttpStatus.CREATED).body(auth.register(r));}
 @Operation(summary="Login and get JWT")
 @PostMapping("/login") AuthResponse login(@Valid @RequestBody LoginRequest r){ return auth.login(r);}
}
