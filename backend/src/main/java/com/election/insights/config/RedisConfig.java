package com.election.insights.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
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

    private RedisSerializer<Object> valueSerializer() {
        ObjectMapper om = new ObjectMapper();
        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        // Use activateDefaultTyping instead of deprecated enableDefaultTyping
        // NON_FINAL skips Java records (they are final) — EVERYTHING includes them
        om.activateDefaultTyping(
            LaissezFaireSubTypeValidator.instance,
            ObjectMapper.DefaultTyping.EVERYTHING,
            JsonTypeInfo.As.PROPERTY
        );
        return new GenericJackson2JsonRedisSerializer(om);
    }

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofSeconds(30))
            .disableCachingNullValues()
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(valueSerializer()));

        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaults)
            .withCacheConfiguration("nationalSummary",     defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("partyStandings",      defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("constituencyResults", defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("stateSummary",        defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("closeContests",       defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("turnoutData",         defaults.entryTtl(Duration.ofSeconds(60)))
            .withCacheConfiguration("constituencyList",    defaults.entryTtl(Duration.ofSeconds(30)))
            .withCacheConfiguration("heatmapData",         defaults.entryTtl(Duration.ofSeconds(60)))
            .build();
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(valueSerializer());
        return template;
    }
}
