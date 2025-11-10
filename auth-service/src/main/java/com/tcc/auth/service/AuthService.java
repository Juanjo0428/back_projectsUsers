package com.tcc.auth.service;

import com.tcc.auth.dto.*;
import com.tcc.auth.exception.*;
import com.tcc.auth.model.Role;
import com.tcc.auth.model.User;
import com.tcc.auth.repository.RoleRepository;
import com.tcc.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final TokenStorageServiceInterface tokenStorageService;

    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        // Buscar usuario por email
        User user = userRepository.findByEmail(request.getEmail())
                .orElse(null);

        // Por seguridad, siempre devolver el mismo mensaje si las credenciales son inválidas
        // Esto previene que se revele si un email existe o no en el sistema
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            // Si el usuario existe, registrar el intento fallido
            if (user != null) {
                auditService.logFailedLogin(user.getId(), request.getEmail(), ipAddress, userAgent);
            } else {
                // Si no existe, crear un log genérico (opcional, puede ser removido para mayor seguridad)
                log.warn("Intento de login fallido para email: {}", request.getEmail());
            }
            throw new BadCredentialsException("Credenciales inválidas");
        }

        if (!user.getEnabled()) {
            auditService.logFailedLogin(user.getId(), request.getEmail(), ipAddress, userAgent);
            throw new UserDisabledException("Usuario deshabilitado");
        }

        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        String token = jwtService.generateToken(user.getId(), user.getEmail(), roles);
        String refreshToken = jwtService.generateRefreshToken(user.getId(), user.getEmail());

        // Guardar refresh token en Redis (7 días)
        tokenStorageService.saveRefreshToken(user.getId().toString(), refreshToken, 604800);

        auditService.logSuccessfulLogin(user.getId(), ipAddress, userAgent);

        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(mapToUserDto(user))
                .expiresIn(jwtService.getExpirationDateFromToken(token).getTime())
                .refreshExpiresIn(System.currentTimeMillis() + 604800000L) // 7 días
                .build();
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("El email ya está registrado");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ValidationException("Las contraseñas no coinciden");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .enabled(true)
                .build();

        // Asignar rol por defecto
        Role defaultRole = roleRepository.findByName("VIEWER")
                .orElseThrow(() -> new RoleNotFoundException("Rol VIEWER no encontrado"));
        user.getRoles().add(defaultRole);

        user = userRepository.save(user);

        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        String token = jwtService.generateToken(user.getId(), user.getEmail(), roles);
        String refreshToken = jwtService.generateRefreshToken(user.getId(), user.getEmail());

        // Guardar refresh token en Redis (7 días)
        tokenStorageService.saveRefreshToken(user.getId().toString(), refreshToken, 604800);

        return AuthResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .user(mapToUserDto(user))
                .expiresIn(jwtService.getExpirationDateFromToken(token).getTime())
                .refreshExpiresIn(System.currentTimeMillis() + 604800000L) // 7 días
                .build();
    }

    public UserDto getCurrentUser(String token) {
        UUID userId = jwtService.getUserIdFromToken(token);
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));
        return mapToUserDto(user);
    }

    public UserDto mapToUserDto(User user) {
        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName())
                .roles(roles)
                .avatar(user.getAvatar())
                .enabled(user.getEnabled())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtService.validateToken(refreshToken) || !jwtService.isRefreshToken(refreshToken)) {
            throw new InvalidTokenException("Refresh token inválido o expirado");
        }

        UUID userId = jwtService.getUserIdFromToken(refreshToken);
        String storedRefreshToken = tokenStorageService.getRefreshToken(userId.toString());

        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new InvalidTokenException("Refresh token inválido");
        }

        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));

        if (!user.getEnabled()) {
            throw new UserDisabledException("Usuario deshabilitado");
        }

        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());

        String newToken = jwtService.generateToken(user.getId(), user.getEmail(), roles);
        String newRefreshToken = jwtService.generateRefreshToken(user.getId(), user.getEmail());

        // Actualizar refresh token en Redis
        tokenStorageService.deleteRefreshToken(userId.toString());
        tokenStorageService.saveRefreshToken(userId.toString(), newRefreshToken, 604800);

        return AuthResponse.builder()
                .token(newToken)
                .refreshToken(newRefreshToken)
                .user(mapToUserDto(user))
                .expiresIn(jwtService.getExpirationDateFromToken(newToken).getTime())
                .refreshExpiresIn(System.currentTimeMillis() + 604800000L)
                .build();
    }

    @Transactional
    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElse(null);
        
        // Por seguridad, no revelar si el email existe o no
        // Siempre devolver éxito para prevenir enumeración de emails
        if (user == null) {
            log.warn("Intento de recuperación de contraseña para email no registrado: {}", email);
            return;
        }

        String resetToken = jwtService.generatePasswordResetToken(user.getId(), user.getEmail());
        
        // Guardar token en Redis (1 hora)
        tokenStorageService.savePasswordResetToken(resetToken, email, 3600);

        // TODO: Enviar email con el token de reset
        // En producción, aquí se enviaría un email con un link como:
        // https://frontend.com/reset-password?token={resetToken}
        log.info("Token de reset de contraseña generado para: {}. Token: {}", email, resetToken);
    }

    @Transactional
    public void resetPassword(String token, String newPassword, String confirmPassword) {
        if (!jwtService.validateToken(token) || !jwtService.isPasswordResetToken(token)) {
            throw new InvalidTokenException("Token de reset inválido o expirado");
        }

        String email = tokenStorageService.getEmailFromPasswordResetToken(token);
        if (email == null) {
            throw new InvalidTokenException("Token de reset no encontrado");
        }

        if (!newPassword.equals(confirmPassword)) {
            throw new ValidationException("Las contraseñas no coinciden");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Eliminar token usado
        tokenStorageService.deletePasswordResetToken(token);

        auditService.logAction(user.getId(), "PASSWORD_RESET", "Contraseña restablecida exitosamente", null);
        log.info("Contraseña restablecida para usuario: {}", user.getId());
    }

    @Transactional
    public void logout(String token) {
        if (jwtService.validateToken(token)) {
            // Agregar token a blacklist hasta su expiración
            Date expirationDate = jwtService.getExpirationDateFromToken(token);
            long expirationSeconds = (expirationDate.getTime() - System.currentTimeMillis()) / 1000;
            if (expirationSeconds > 0) {
                tokenStorageService.blacklistToken(token, expirationSeconds);
            }

            // También eliminar refresh token si existe
            try {
                UUID userId = jwtService.getUserIdFromToken(token);
                tokenStorageService.deleteRefreshToken(userId.toString());
            } catch (Exception e) {
                log.warn("No se pudo eliminar refresh token: {}", e.getMessage());
            }
        }
    }

    @Transactional
    public UserDto updateUser(UUID id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new EmailAlreadyExistsException("El email ya está en uso");
            }
            user.setEmail(request.getEmail());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }

        user = userRepository.save(user);
        return mapToUserDto(user);
    }

    @Transactional
    public void assignRole(UUID userId, String roleName) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException("Rol no encontrado: " + roleName));

        if (!user.getRoles().contains(role)) {
            user.getRoles().add(role);
            userRepository.save(user);
            log.info("Rol {} asignado al usuario {}", roleName, userId);
        }
    }

    @Transactional
    public void removeRole(UUID userId, String roleName) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UserNotFoundException("Usuario no encontrado"));

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException("Rol no encontrado: " + roleName));

        if (user.getRoles().contains(role)) {
            user.getRoles().remove(role);
            userRepository.save(user);
            log.info("Rol {} removido del usuario {}", roleName, userId);
        }
    }
}

