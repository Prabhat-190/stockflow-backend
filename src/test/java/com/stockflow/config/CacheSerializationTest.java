package com.stockflow.config;
import com.stockflow.dto.*; import com.stockflow.dto.ProductDtos.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
/** Verifies cached DTOs survive the Redis JSON serializer round-trip. */
class CacheSerializationTest {
 GenericJackson2JsonRedisSerializer serializer=CacheConfig.redisSerializer();
 ProductResponse sample(){ return new ProductResponse(1L,"Mouse","d","Electronics",
   new BigDecimal("899.00"),true,10,LocalDateTime.now(),LocalDateTime.now()); }
 @Test void productResponseRoundTrip(){
  byte[] bytes=serializer.serialize(sample());
  Object back=serializer.deserialize(bytes);
  assertInstanceOf(ProductResponse.class,back);
  assertEquals("Mouse",((ProductResponse)back).name());
 }
 @Test void pageResponseRoundTrip(){
  var page=new PageResponse<>(List.of(sample()),0,10,1,1);
  Object back=serializer.deserialize(serializer.serialize(page));
  assertInstanceOf(PageResponse.class,back);
  assertEquals(1,((PageResponse<?>)back).totalElements());
 }
}
