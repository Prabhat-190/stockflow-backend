package com.stockflow.security;
import com.stockflow.repository.UserRepository; import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.slf4j.*; import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority; import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter; import java.io.IOException; import java.util.List;
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
 private static final Logger log=LoggerFactory.getLogger(JwtAuthenticationFilter.class);
 private final JwtService jwt; private final UserRepository users;
 public JwtAuthenticationFilter(JwtService jwt,UserRepository users){this.jwt=jwt;this.users=users;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException{
  String header=req.getHeader("Authorization");
  if(header!=null&&header.startsWith("Bearer ")){
   String token=header.substring(7);
   if(jwt.isValid(token)){
     users.findByEmail(jwt.extractEmail(token)).ifPresent(u->{
       var auth=new UsernamePasswordAuthenticationToken(u,null,List.of(new SimpleGrantedAuthority("ROLE_"+u.getRole().name())));
       SecurityContextHolder.getContext().setAuthentication(auth);});
   } else log.warn("Invalid JWT presented for {}",req.getRequestURI());
  }
  chain.doFilter(req,res);
 }
}
