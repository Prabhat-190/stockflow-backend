package com.stockflow.dto;
import jakarta.validation.constraints.*;
public class AuthDtos {
 public record RegisterRequest(@NotBlank String name,@Email @NotBlank String email,@Size(min=8,message="password must be at least 8 characters") String password){}
 public record LoginRequest(@Email @NotBlank String email,@NotBlank String password){}
 public record AuthResponse(String token,String tokenType,Long userId,String name,String email,String role){}
 public record UserResponse(Long id,String name,String email,String role){}
}
