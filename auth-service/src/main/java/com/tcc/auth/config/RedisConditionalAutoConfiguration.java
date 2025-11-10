package com.tcc.auth.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Configuración condicional para Redis.
 * Solo importa RedisAutoConfiguration cuando app.token-storage.type=redis
 */
@Configuration
@ConditionalOnProperty(name = "app.token-storage.type", havingValue = "redis", matchIfMissing = false)
@Import(RedisAutoConfiguration.class)
public class RedisConditionalAutoConfiguration {
    // Esta clase importa RedisAutoConfiguration solo cuando se necesita Redis
}


