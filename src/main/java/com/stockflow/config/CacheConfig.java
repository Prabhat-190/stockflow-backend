package com.stockflow.config;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.beans.factory.annotation.Value; import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager; import org.springframework.context.annotation.*;
import org.springframework.data.redis.cache.*; import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.*;
import java.time.Duration; import java.util.Set;
@Configuration
public class CacheConfig {
 /** JSON serializer for cached DTOs. JavaTimeModule is required for LocalDateTime fields;
     default typing stores the class name so records deserialize back to the right type. */
 static GenericJackson2JsonRedisSerializer redisSerializer(){
  ObjectMapper mapper=new ObjectMapper();
  mapper.registerModule(new JavaTimeModule());
  // EVERYTHING (not NON_FINAL): our DTOs are records, which are final classes.
  var typer=new ObjectMapper.DefaultTypeResolverBuilder(ObjectMapper.DefaultTyping.EVERYTHING,
    BasicPolymorphicTypeValidator.builder().allowIfSubType(Object.class).build());
  typer.init(JsonTypeInfo.Id.CLASS,null);
  typer.inclusion(JsonTypeInfo.As.PROPERTY);
  mapper.setDefaultTyping(typer);
  return new GenericJackson2JsonRedisSerializer(mapper);
 }
 /** Redis cache in normal runs; in-memory cache in tests (stockflow.cache.redis=false). */
 @Bean CacheManager cacheManager(RedisConnectionFactory factory,
   @Value("${stockflow.cache.redis:true}")boolean useRedis,@Value("${stockflow.cache.ttl-minutes:10}")long ttlMinutes){
  if(!useRedis) return new ConcurrentMapCacheManager("products","productList");
  var config=RedisCacheConfiguration.defaultCacheConfig()
    .entryTtl(Duration.ofMinutes(ttlMinutes))
    .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(redisSerializer()))
    .disableCachingNullValues();
  return RedisCacheManager.builder(factory).cacheDefaults(config)
    .initialCacheNames(Set.of("products","productList")).build();
 }
}
