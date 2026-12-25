package com.stockflow.dto;
import org.springframework.data.domain.Page; import java.util.List; import java.util.function.Function;
public record PageResponse<T>(List<T> content,int page,int size,long totalElements,int totalPages){
 public static <A,B> PageResponse<B> of(Page<A> p,Function<A,B> f){
  return new PageResponse<>(p.getContent().stream().map(f).toList(),p.getNumber(),p.getSize(),p.getTotalElements(),p.getTotalPages());}
}
