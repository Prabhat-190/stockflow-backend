package com.stockflow.service;
import com.stockflow.dto.AuthDtos.*; import com.stockflow.entity.*; import com.stockflow.exception.*;
import com.stockflow.repository.UserRepository; import com.stockflow.security.JwtService;
import org.slf4j.*; import org.springframework.security.crypto.password.PasswordEncoder; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AuthService {
 private static final Logger log=LoggerFactory.getLogger(AuthService.class);
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 public AuthService(UserRepository users,PasswordEncoder encoder,JwtService jwt){this.users=users;this.encoder=encoder;this.jwt=jwt;}
 @Transactional
 public AuthResponse register(RegisterRequest req){
  if(users.existsByEmail(req.email())) throw new DuplicateEmailException("Email already registered: "+req.email());
  // Public registration ALWAYS creates a CUSTOMER. There is no role field in the request,
  // so a user can never make themselves ADMIN.
  User u=users.save(User.builder().name(req.name()).email(req.email())
    .password(encoder.encode(req.password())).role(Role.CUSTOMER).build());
  log.info("Registered customer id={}",u.getId());
  return toAuth(u);
 }
 public AuthResponse login(LoginRequest req){
  User u=users.findByEmail(req.email()).orElseThrow(()->{
    log.warn("Login failed: unknown email"); return new InvalidCredentialsException("Invalid email or password");});
  if(!encoder.matches(req.password(),u.getPassword())){
    log.warn("Login failed: bad password for user id={}",u.getId());
    throw new InvalidCredentialsException("Invalid email or password");}
  return toAuth(u);
 }
 private AuthResponse toAuth(User u){ return new AuthResponse(jwt.generateToken(u),"Bearer",u.getId(),u.getName(),u.getEmail(),u.getRole().name()); }
}
