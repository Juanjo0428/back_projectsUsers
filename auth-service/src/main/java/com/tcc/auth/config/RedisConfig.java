package com.tcc.auth.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Configuración de Redis.
 * Solo se activa cuando app.token-storage.type=redis
 */
@Configuration
@ConditionalOnProperty(name = "app.token-storage.type", havingValue = "redis", matchIfMissing = false)
@ConditionalOnClass(RedisConnectionFactory.class)
public class RedisConfig {

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}



