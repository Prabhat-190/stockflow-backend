package com.stockflow.config;
import com.stockflow.security.*; import org.springframework.context.annotation.*; import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity; import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain; import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
 @Bean SecurityFilterChain filterChain(HttpSecurity http,JwtAuthenticationFilter jwtFilter,RateLimitFilter rateLimit) throws Exception{
  http.csrf(c->c.disable()).cors(c->{})
   .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a
     .requestMatchers("/api/auth/**","/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/actuator/health","/","/index.html","/favicon.ico").permitAll()
     .requestMatchers(HttpMethod.GET,"/api/products","/api/products/*").permitAll()
     .requestMatchers("/api/admin/**").hasRole("ADMIN")
     .requestMatchers(HttpMethod.POST,"/api/products").hasRole("ADMIN")
     .requestMatchers(HttpMethod.PUT,"/api/products/*").hasRole("ADMIN")
     .requestMatchers(HttpMethod.DELETE,"/api/products/*").hasRole("ADMIN")
     .requestMatchers(HttpMethod.PATCH,"/api/inventory/**").hasRole("ADMIN")
     .anyRequest().authenticated())
   .exceptionHandling(e->e
     .authenticationEntryPoint((req,res,ex)->{res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"status\":401,\"message\":\"Unauthorized\"}");})
     .accessDeniedHandler((req,res,ex)->{res.setStatus(403);res.setContentType("application/json");res.getWriter().write("{\"status\":403,\"message\":\"Forbidden\"}");}))
   .addFilterBefore(rateLimit,UsernamePasswordAuthenticationFilter.class)
   .addFilterBefore(jwtFilter,UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
}
