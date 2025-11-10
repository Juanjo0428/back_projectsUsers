package com.tcc.auth.service;

import com.tcc.auth.exception.ServiceUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@ConditionalOnProperty(name = "app.token-storage.type", havingValue = "redis", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class TokenStorageService implements TokenStorageServiceInterface {

    private final StringRedisTemplate redisTemplate;

    private static final String REFRESH_TOKEN_PREFIX = "refresh_token:";
    private static final String PASSWORD_RESET_TOKEN_PREFIX = "password_reset:";
    private static final String BLACKLIST_TOKEN_PREFIX = "blacklist:";

    @Override
    public void saveRefreshToken(String userId, String refreshToken, long expirationSeconds) {
        try {
            String key = REFRESH_TOKEN_PREFIX + userId;
            redisTemplate.opsForValue().set(key, refreshToken, expirationSeconds, TimeUnit.SECONDS);
            log.debug("Refresh token guardado en Redis para usuario: {}", userId);
        } catch (RedisConnectionFailureException e) {
            log.error("Error al guardar refresh token en Redis: {}", e.getMessage());
            throw new ServiceUnavailableException("No se pudo guardar el token de refresco. El servicio de caché no está disponible.", e);
        }
    }

    @Override
    public String getRefreshToken(String userId) {
        try {
            String key = REFRESH_TOKEN_PREFIX + userId;
            return redisTemplate.opsForValue().get(key);
        } catch (RedisConnectionFailureException e) {
            log.error("Error al obtener refresh token de Redis: {}", e.getMessage());
            throw new ServiceUnavailableException("No se pudo obtener el token de refresco. El servicio de caché no está disponible.", e);
        }
    }

    @Override
    public void deleteRefreshToken(String userId) {
        try {
            String key = REFRESH_TOKEN_PREFIX + userId;
            redisTemplate.delete(key);
            log.debug("Refresh token eliminado para usuario: {}", userId);
        } catch (RedisConnectionFailureException e) {
            log.error("Error al eliminar refresh token de Redis: {}", e.getMessage());
            // No lanzamos excepción aquí porque la eliminación es menos crítica
            // El token simplemente expirará naturalmente
        }
    }

    @Override
    public void savePasswordResetToken(String token, String email, long expirationSeconds) {
        try {
            String key = PASSWORD_RESET_TOKEN_PREFIX + token;
            redisTemplate.opsForValue().set(key, email, expirationSeconds, TimeUnit.SECONDS);
            log.debug("Token de reset de contraseña guardado en Redis para email: {}", email);
        } catch (RedisConnectionFailureException e) {
            log.error("Error al guardar token de reset de contraseña en Redis: {}", e.getMessage());
            throw new ServiceUnavailableException("No se pudo guardar el token de reset de contraseña. El servicio de caché no está disponible.", e);
        }
    }

    @Override
    public String getEmailFromPasswordResetToken(String token) {
        try {
            String key = PASSWORD_RESET_TOKEN_PREFIX + token;
            return redisTemplate.opsForValue().get(key);
        } catch (RedisConnectionFailureException e) {
            log.error("Error al obtener token de reset de contraseña de Redis: {}", e.getMessage());
            throw new ServiceUnavailableException("No se pudo obtener el token de reset de contraseña. El servicio de caché no está disponible.", e);
        }
    }

    @Override
    public void deletePasswordResetToken(String token) {
        try {
            String key = PASSWORD_RESET_TOKEN_PREFIX + token;
            redisTemplate.delete(key);
            log.debug("Token de reset de contraseña eliminado");
        } catch (RedisConnectionFailureException e) {
            log.error("Error al eliminar token de reset de contraseña de Redis: {}", e.getMessage());
            // No lanzamos excepción aquí porque la eliminación es menos crítica
        }
    }

    @Override
    public void blacklistToken(String token, long expirationSeconds) {
        try {
            String key = BLACKLIST_TOKEN_PREFIX + token;
            redisTemplate.opsForValue().set(key, "true", expirationSeconds, TimeUnit.SECONDS);
            log.debug("Token agregado a blacklist en Redis");
        } catch (RedisConnectionFailureException e) {
            log.error("Error al agregar token a blacklist en Redis: {}", e.getMessage());
            // No lanzamos excepción aquí porque la blacklist es una funcionalidad de seguridad adicional
            // Si Redis no está disponible, simplemente no se podrá blacklistear el token
            // pero el token seguirá siendo válido solo hasta su expiración natural
        }
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        try {
            String key = BLACKLIST_TOKEN_PREFIX + token;
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (RedisConnectionFailureException e) {
            log.error("Error al verificar blacklist de token en Redis: {}", e.getMessage());
            // Si Redis no está disponible, asumimos que el token NO está en blacklist
            // Esto permite que el sistema siga funcionando aunque Redis esté caído
            return false;
        }
    }
}



