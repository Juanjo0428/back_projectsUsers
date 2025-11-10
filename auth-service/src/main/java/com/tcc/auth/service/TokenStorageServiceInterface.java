package com.tcc.auth.service;

/**
 * Interfaz para el almacenamiento de tokens.
 * Permite diferentes implementaciones (Redis, memoria, etc.)
 */
public interface TokenStorageServiceInterface {
    
    void saveRefreshToken(String userId, String refreshToken, long expirationSeconds);
    
    String getRefreshToken(String userId);
    
    void deleteRefreshToken(String userId);
    
    void savePasswordResetToken(String token, String email, long expirationSeconds);
    
    String getEmailFromPasswordResetToken(String token);
    
    void deletePasswordResetToken(String token);
    
    void blacklistToken(String token, long expirationSeconds);
    
    boolean isTokenBlacklisted(String token);
}


