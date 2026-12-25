package com.stockflow.exception;
import jakarta.servlet.http.HttpServletRequest; import org.slf4j.*; import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*; import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime; import java.util.stream.Collectors;
@RestControllerAdvice
public class GlobalExceptionHandler {
 private static final Logger log=LoggerFactory.getLogger(GlobalExceptionHandler.class);
 public record ErrorResponse(LocalDateTime timestamp,int status,String message,String path){}
 private ResponseEntity<ErrorResponse> err(HttpStatus s,String m,HttpServletRequest r){
   return ResponseEntity.status(s).body(new ErrorResponse(LocalDateTime.now(),s.value(),m,r.getRequestURI()));}
 @ExceptionHandler({ProductNotFoundException.class,UserNotFoundException.class,OrderNotFoundException.class})
 ResponseEntity<ErrorResponse> notFound(RuntimeException e,HttpServletRequest r){return err(HttpStatus.NOT_FOUND,e.getMessage(),r);}
 @ExceptionHandler({InsufficientStockException.class,InvalidOrderStatusException.class,DuplicateEmailException.class,DataIntegrityViolationException.class})
 ResponseEntity<ErrorResponse> conflict(RuntimeException e,HttpServletRequest r){
   String m=e instanceof DataIntegrityViolationException?"Request conflicts with existing data (possible duplicate)":e.getMessage();
   return err(HttpStatus.CONFLICT,m,r);}
 @ExceptionHandler(ForbiddenException.class) ResponseEntity<ErrorResponse> forbidden(ForbiddenException e,HttpServletRequest r){return err(HttpStatus.FORBIDDEN,e.getMessage(),r);}
 @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ErrorResponse> denied(AccessDeniedException e,HttpServletRequest r){return err(HttpStatus.FORBIDDEN,"Access denied",r);}
 @ExceptionHandler(InvalidCredentialsException.class) ResponseEntity<ErrorResponse> unauth(InvalidCredentialsException e,HttpServletRequest r){return err(HttpStatus.UNAUTHORIZED,e.getMessage(),r);}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e,HttpServletRequest r){
   String m=e.getBindingResult().getFieldErrors().stream().map(f->f.getField()+": "+f.getDefaultMessage()).collect(Collectors.joining(", "));
   return err(HttpStatus.BAD_REQUEST,m,r);}
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<ErrorResponse> bad(IllegalArgumentException e,HttpServletRequest r){return err(HttpStatus.BAD_REQUEST,e.getMessage(),r);}
 @ExceptionHandler(Exception.class) ResponseEntity<ErrorResponse> other(Exception e,HttpServletRequest r){
   log.error("Unhandled error on {}",r.getRequestURI(),e); return err(HttpStatus.INTERNAL_SERVER_ERROR,"Internal server error",r);}
}
