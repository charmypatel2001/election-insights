package com.election.insights.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.cache.*;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.*;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofSeconds(30))
            .disableCachingNullValues()
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new GenericJackson2JsonRedisSerializer()));

        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaults)
            .withCacheConfiguration("nationalSummary",   defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("partyStandings",    defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("constituencyResults", defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("stateSummary",      defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("closeContests",     defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("turnoutData",       defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("constituencyList",  defaults.entryTtl(Duration.ofSeconds(30)))
            .build();
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return template;
    }
}
