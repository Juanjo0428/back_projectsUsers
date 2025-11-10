package com.tcc.auth.service;

import com.tcc.auth.model.AuditLog;
import com.tcc.auth.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void logSuccessfulLogin(UUID userId, String ipAddress, String userAgent) {
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .action("LOGIN_SUCCESS")
                .details("Login exitoso")
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .build();
        auditLogRepository.save(auditLog);
        log.info("Login exitoso para usuario: {}", userId);
    }

    @Transactional
    public void logFailedLogin(UUID userId, String email, String ipAddress, String userAgent) {
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .action("LOGIN_FAILED")
                .details("Intento de login fallido para email: " + email)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .build();
        auditLogRepository.save(auditLog);
        log.warn("Intento de login fallido para email: {}", email);
    }

    @Transactional
    public void logAction(UUID userId, String action, String details, String ipAddress) {
        AuditLog auditLog = AuditLog.builder()
                .userId(userId)
                .action(action)
                .details(details)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(auditLog);
    }
}

