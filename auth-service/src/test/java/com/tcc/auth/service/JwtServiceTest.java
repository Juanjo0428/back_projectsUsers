package com.tcc.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtService Tests")
class JwtServiceTest {

    @InjectMocks
    private JwtService jwtService;

    private UUID userId;
    private String email;
    private List<String> roles;
    private String secretKey;
    private Long expiration;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "test@example.com";
        roles = Arrays.asList("ADMIN", "USER");
        
        // Configurar propiedades usando ReflectionTestUtils
        secretKey = "mySecretKeyForTestingPurposesOnly12345678901234567890";
        expiration = 3600000L; // 1 hora en milisegundos
        
        ReflectionTestUtils.setField(jwtService, "secretKey", secretKey);
        ReflectionTestUtils.setField(jwtService, "expiration", expiration);
        ReflectionTestUtils.setField(jwtService, "refreshExpiration", 604800000L); // 7 días
        ReflectionTestUtils.setField(jwtService, "passwordResetExpiration", 3600000L); // 1 hora
    }

    @Test
    @DisplayName("Should generate valid access token")
    void testGenerateToken() {
        // When
        String token = jwtService.generateToken(userId, email, roles);

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(token.split("\\.")).hasSize(3); // JWT tiene 3 partes: header.payload.signature
    }

    @Test
    @DisplayName("Should extract userId from token")
    void testGetUserIdFromToken() {
        // Given
        String token = jwtService.generateToken(userId, email, roles);

        // When
        UUID extractedUserId = jwtService.getUserIdFromToken(token);

        // Then
        assertThat(extractedUserId).isEqualTo(userId);
    }

    @Test
    @DisplayName("Should extract email from token")
    void testGetEmailFromToken() {
        // Given
        String token = jwtService.generateToken(userId, email, roles);

        // When
        String extractedEmail = jwtService.getEmailFromToken(token);

        // Then
        assertThat(extractedEmail).isEqualTo(email);
    }

    @Test
    @DisplayName("Should extract roles from token")
    void testGetRolesFromToken() {
        // Given
        String token = jwtService.generateToken(userId, email, roles);

        // When
        List<String> extractedRoles = jwtService.getRolesFromToken(token);

        // Then
        assertThat(extractedRoles).isNotNull();
        assertThat(extractedRoles).containsExactlyElementsOf(roles);
    }

    @Test
    @DisplayName("Should validate valid token")
    void testValidateTokenSuccess() {
        // Given
        String token = jwtService.generateToken(userId, email, roles);

        // When
        Boolean isValid = jwtService.validateToken(token);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("Should generate valid refresh token")
    void testGenerateRefreshToken() {
        // When
        String refreshToken = jwtService.generateRefreshToken(userId, email);

        // Then
        assertThat(refreshToken).isNotNull();
        assertThat(refreshToken).isNotEmpty();
        assertThat(refreshToken.split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("Should identify refresh token")
    void testIsRefreshToken() {
        // Given
        String refreshToken = jwtService.generateRefreshToken(userId, email);
        String accessToken = jwtService.generateToken(userId, email, roles);

        // When
        Boolean isRefresh = jwtService.isRefreshToken(refreshToken);
        Boolean isAccessRefresh = jwtService.isRefreshToken(accessToken);

        // Then
        assertThat(isRefresh).isTrue();
        assertThat(isAccessRefresh).isFalse();
    }

    @Test
    @DisplayName("Should generate valid password reset token")
    void testGeneratePasswordResetToken() {
        // When
        String resetToken = jwtService.generatePasswordResetToken(userId, email);

        // Then
        assertThat(resetToken).isNotNull();
        assertThat(resetToken).isNotEmpty();
        assertThat(resetToken.split("\\.")).hasSize(3);
    }

    @Test
    @DisplayName("Should identify password reset token")
    void testIsPasswordResetToken() {
        // Given
        String resetToken = jwtService.generatePasswordResetToken(userId, email);
        String accessToken = jwtService.generateToken(userId, email, roles);

        // When
        Boolean isReset = jwtService.isPasswordResetToken(resetToken);
        Boolean isAccessReset = jwtService.isPasswordResetToken(accessToken);

        // Then
        assertThat(isReset).isTrue();
        assertThat(isAccessReset).isFalse();
    }

    @Test
    @DisplayName("Should get expiration date from token")
    void testGetExpirationDateFromToken() {
        // Given
        String token = jwtService.generateToken(userId, email, roles);

        // When
        Date expirationDate = jwtService.getExpirationDateFromToken(token);

        // Then
        assertThat(expirationDate).isNotNull();
        assertThat(expirationDate).isAfter(new Date());
    }

    @Test
    @DisplayName("Should throw exception for invalid token")
    void testValidateInvalidToken() {
        // Given
        String invalidToken = "invalid.token.here";

        // When/Then
        assertThatThrownBy(() -> jwtService.validateToken(invalidToken))
                .isInstanceOf(Exception.class);
    }

    @Test
    @DisplayName("Should throw exception when extracting from invalid token")
    void testExtractFromInvalidToken() {
        // Given
        String invalidToken = "invalid.token.here";

        // When/Then
        assertThatThrownBy(() -> jwtService.getUserIdFromToken(invalidToken))
                .isInstanceOf(Exception.class);
    }
}


