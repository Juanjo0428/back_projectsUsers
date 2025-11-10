package com.tcc.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Implementación en memoria del almacenamiento de tokens.
 * Se usa cuando Redis no está disponible (solo para desarrollo).
 * 
 * ⚠️ ADVERTENCIA: Esta implementación NO es adecuada para producción.
 * Los tokens se perderán si el servicio se reinicia.
 */
@Service
@ConditionalOnProperty(name = "app.token-storage.type", havingValue = "memory", matchIfMissing = false)
@Slf4j
public class InMemoryTokenStorageService implements TokenStorageServiceInterface {

    private final Map<String, TokenEntry> tokenStore = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public InMemoryTokenStorageService() {
        // Limpiar tokens expirados cada minuto
        scheduler.scheduleAtFixedRate(this::cleanExpiredTokens, 1, 1, TimeUnit.MINUTES);
        log.warn("═══════════════════════════════════════════════════════════════");
        log.warn("⚠️  USANDO ALMACENAMIENTO DE TOKENS EN MEMORIA");
        log.warn("   Esta implementación NO es adecuada para producción");
        log.warn("   Los tokens se perderán si el servicio se reinicia");
        log.warn("═══════════════════════════════════════════════════════════════");
    }

    @Override
    public void saveRefreshToken(String userId, String refreshToken, long expirationSeconds) {
        String key = "refresh_token:" + userId;
        long expirationTime = System.currentTimeMillis() + (expirationSeconds * 1000);
        tokenStore.put(key, new TokenEntry(refreshToken, expirationTime));
        log.debug("Refresh token guardado en memoria para usuario: {}", userId);
    }

    @Override
    public String getRefreshToken(String userId) {
        String key = "refresh_token:" + userId;
        TokenEntry entry = tokenStore.get(key);
        if (entry == null || entry.isExpired()) {
            if (entry != null && entry.isExpired()) {
                tokenStore.remove(key);
            }
            return null;
        }
        return entry.value;
    }

    @Override
    public void deleteRefreshToken(String userId) {
        String key = "refresh_token:" + userId;
        tokenStore.remove(key);
        log.debug("Refresh token eliminado de memoria para usuario: {}", userId);
    }

    @Override
    public void savePasswordResetToken(String token, String email, long expirationSeconds) {
        String key = "password_reset:" + token;
        long expirationTime = System.currentTimeMillis() + (expirationSeconds * 1000);
        tokenStore.put(key, new TokenEntry(email, expirationTime));
        log.debug("Token de reset de contraseña guardado en memoria para email: {}", email);
    }

    @Override
    public String getEmailFromPasswordResetToken(String token) {
        String key = "password_reset:" + token;
        TokenEntry entry = tokenStore.get(key);
        if (entry == null || entry.isExpired()) {
            if (entry != null && entry.isExpired()) {
                tokenStore.remove(key);
            }
            return null;
        }
        return entry.value;
    }

    @Override
    public void deletePasswordResetToken(String token) {
        String key = "password_reset:" + token;
        tokenStore.remove(key);
        log.debug("Token de reset de contraseña eliminado de memoria");
    }

    @Override
    public void blacklistToken(String token, long expirationSeconds) {
        String key = "blacklist:" + token;
        long expirationTime = System.currentTimeMillis() + (expirationSeconds * 1000);
        tokenStore.put(key, new TokenEntry("true", expirationTime));
        log.debug("Token agregado a blacklist en memoria");
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        String key = "blacklist:" + token;
        TokenEntry entry = tokenStore.get(key);
        if (entry == null || entry.isExpired()) {
            if (entry != null && entry.isExpired()) {
                tokenStore.remove(key);
            }
            return false;
        }
        return true;
    }

    private void cleanExpiredTokens() {
        long currentTime = System.currentTimeMillis();
        tokenStore.entrySet().removeIf(entry -> entry.getValue().isExpired(currentTime));
    }

    private static class TokenEntry {
        final String value;
        final long expirationTime;

        TokenEntry(String value, long expirationTime) {
            this.value = value;
            this.expirationTime = expirationTime;
        }

        boolean isExpired() {
            return isExpired(System.currentTimeMillis());
        }

        boolean isExpired(long currentTime) {
            return currentTime > expirationTime;
        }
    }
}


