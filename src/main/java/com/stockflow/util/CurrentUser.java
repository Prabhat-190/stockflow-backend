package com.stockflow.util;
import com.stockflow.entity.User; import com.stockflow.exception.InvalidCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
public final class CurrentUser {
 private CurrentUser(){}
 public static User get(){
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null||!(auth.getPrincipal() instanceof User u)) throw new InvalidCredentialsException("Unauthorized");
  return u;
 }
}
