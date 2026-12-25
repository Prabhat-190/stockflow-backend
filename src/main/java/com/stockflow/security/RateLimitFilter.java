package com.stockflow.security;
import jakarta.servlet.*; import jakarta.servlet.http.*; import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException; import java.time.Duration;
/** Simple Redis fixed-window rate limit per client IP. Fails open if Redis is unavailable:
    rate limiting must never take the whole API down. */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
 private static final Logger log=LoggerFactory.getLogger(RateLimitFilter.class);
 private final StringRedisTemplate redis; private final boolean enabled; private final int limit;
 public RateLimitFilter(StringRedisTemplate redis,@Value("${stockflow.rate-limit.enabled:true}")boolean enabled,
   @Value("${stockflow.rate-limit.requests-per-minute:120}")int limit){this.redis=redis;this.enabled=enabled;this.limit=limit;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException{
  if(enabled&&req.getRequestURI().startsWith("/api/")){
   try{
     String key="rate:"+req.getRemoteAddr()+":"+(System.currentTimeMillis()/60000);
     Long count=redis.opsForValue().increment(key);
     if(count!=null&&count==1) redis.expire(key,Duration.ofMinutes(2));
     if(count!=null&&count>limit){
       res.setStatus(429); res.setContentType("application/json");
       res.getWriter().write("{\"status\":429,\"message\":\"Too many requests, please retry later\"}"); return;
     }
   }catch(Exception e){ log.warn("Rate limiter unavailable, failing open: {}",e.getMessage()); }
  }
  chain.doFilter(req,res);
 }
}
