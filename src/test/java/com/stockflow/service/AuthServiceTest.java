package com.stockflow.service;
import com.stockflow.dto.AuthDtos.*; import com.stockflow.entity.*; import com.stockflow.exception.*;
import com.stockflow.repository.UserRepository; import com.stockflow.security.JwtService;
import org.junit.jupiter.api.Test; import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*; import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder; import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*; import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
 @Mock UserRepository users; @Mock PasswordEncoder encoder; @Mock JwtService jwt;
 @InjectMocks AuthService auth;
 @Test void registerCreatesCustomerWithEncodedPassword(){
  when(users.existsByEmail("a@b.com")).thenReturn(false);
  when(encoder.encode("password123")).thenReturn("hash");
  when(users.save(any())).thenAnswer(i->{User u=i.getArgument(0);u.setId(1L);return u;});
  when(jwt.generateToken(any())).thenReturn("token");
  var r=auth.register(new RegisterRequest("A","a@b.com","password123"));
  assertEquals("CUSTOMER",r.role()); assertEquals("token",r.token());
  verify(users).save(argThat(u->u.getRole()==Role.CUSTOMER&&u.getPassword().equals("hash")));
 }
 @Test void registerDuplicateEmailRejected(){
  when(users.existsByEmail("a@b.com")).thenReturn(true);
  assertThrows(DuplicateEmailException.class,()->auth.register(new RegisterRequest("A","a@b.com","password123")));
 }
 @Test void loginSuccess(){
  User u=User.builder().id(1L).name("A").email("a@b.com").password("hash").role(Role.CUSTOMER).build();
  when(users.findByEmail("a@b.com")).thenReturn(Optional.of(u));
  when(encoder.matches("password123","hash")).thenReturn(true);
  when(jwt.generateToken(u)).thenReturn("token");
  assertEquals("token",auth.login(new LoginRequest("a@b.com","password123")).token());
 }
 @Test void loginWrongPasswordRejected(){
  User u=User.builder().id(1L).email("a@b.com").password("hash").role(Role.CUSTOMER).build();
  when(users.findByEmail("a@b.com")).thenReturn(Optional.of(u));
  when(encoder.matches(any(),any())).thenReturn(false);
  assertThrows(InvalidCredentialsException.class,()->auth.login(new LoginRequest("a@b.com","wrong-password")));
 }
 @Test void loginUnknownEmailRejected(){
  when(users.findByEmail(any())).thenReturn(Optional.empty());
  assertThrows(InvalidCredentialsException.class,()->auth.login(new LoginRequest("x@b.com","password123")));
 }
}
