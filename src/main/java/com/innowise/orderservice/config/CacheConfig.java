package com.innowise.orderservice.config;

import com.innowise.orderservice.integration.user.dto.UserDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

/**
 * Redis cache for userService profiles.
 * <p>
 * The cache is an optimization, not a dependency: {@link #errorHandler()} turns
 * any Redis failure into a cache miss, so an unavailable cache never breaks an
 * order request.
 */
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String USERS_CACHE = "users";

    private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer(
            JsonMapper jsonMapper,
            @Value("${app.cache.users.ttl:10m}") Duration usersTtl) {
        RedisCacheConfiguration usersCache = RedisCacheConfiguration.defaultCacheConfig()
                // Namespace the keys: userService caches its own "users" entries in
                // the same shared Redis, but with a different DTO shape and key space.
                .computePrefixWith(cacheName -> "orderService:" + cacheName + "::")
                .entryTtl(usersTtl)
                .disableCachingNullValues()
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new JacksonJsonRedisSerializer<>(jsonMapper, UserDto.class)));

        return builder -> builder.withCacheConfiguration(USERS_CACHE, usersCache);
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Cache read failed (cache={}, key={}): {}",
                        cache.getName(), key, exception.toString());
            }

            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
                log.warn("Cache write failed (cache={}, key={}): {}",
                        cache.getName(), key, exception.toString());
            }

            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
                log.warn("Cache evict failed (cache={}, key={}): {}",
                        cache.getName(), key, exception.toString());
            }

            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                log.warn("Cache clear failed (cache={}): {}",
                        cache.getName(), exception.toString());
            }
        };
    }
}
