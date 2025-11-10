package com.tcc.auth.service;

import com.tcc.auth.model.AuditLog;
import com.tcc.auth.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuditService Tests")
class AuditServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditService auditService;

    private UUID userId;
    private String email;
    private String ipAddress;
    private String userAgent;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "test@example.com";
        ipAddress = "192.168.1.1";
        userAgent = "Mozilla/5.0";
    }

    @Test
    @DisplayName("Should log successful login")
    void testLogSuccessfulLogin() {
        // Given
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        auditService.logSuccessfulLogin(userId, ipAddress, userAgent);

        // Then
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, times(1)).save(auditLogCaptor.capture());
        
        AuditLog savedLog = auditLogCaptor.getValue();
        assertThat(savedLog.getUserId()).isEqualTo(userId);
        assertThat(savedLog.getAction()).isEqualTo("LOGIN_SUCCESS");
        assertThat(savedLog.getDetails()).isEqualTo("Login exitoso");
        assertThat(savedLog.getIpAddress()).isEqualTo(ipAddress);
        assertThat(savedLog.getUserAgent()).isEqualTo(userAgent);
    }

    @Test
    @DisplayName("Should log failed login")
    void testLogFailedLogin() {
        // Given
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        auditService.logFailedLogin(userId, email, ipAddress, userAgent);

        // Then
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, times(1)).save(auditLogCaptor.capture());
        
        AuditLog savedLog = auditLogCaptor.getValue();
        assertThat(savedLog.getUserId()).isEqualTo(userId);
        assertThat(savedLog.getAction()).isEqualTo("LOGIN_FAILED");
        assertThat(savedLog.getDetails()).contains("Intento de login fallido para email: " + email);
        assertThat(savedLog.getIpAddress()).isEqualTo(ipAddress);
        assertThat(savedLog.getUserAgent()).isEqualTo(userAgent);
    }

    @Test
    @DisplayName("Should log action")
    void testLogAction() {
        // Given
        String action = "PASSWORD_RESET";
        String details = "Contraseña restablecida exitosamente";
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        auditService.logAction(userId, action, details, ipAddress);

        // Then
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, times(1)).save(auditLogCaptor.capture());
        
        AuditLog savedLog = auditLogCaptor.getValue();
        assertThat(savedLog.getUserId()).isEqualTo(userId);
        assertThat(savedLog.getAction()).isEqualTo(action);
        assertThat(savedLog.getDetails()).isEqualTo(details);
        assertThat(savedLog.getIpAddress()).isEqualTo(ipAddress);
    }
}


