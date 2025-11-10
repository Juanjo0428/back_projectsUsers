package com.tcc.auth.service;

import com.tcc.auth.dto.AuthResponse;
import com.tcc.auth.dto.LoginRequest;
import com.tcc.auth.dto.RegisterRequest;
import com.tcc.auth.exception.BadCredentialsException;
import com.tcc.auth.exception.EmailAlreadyExistsException;
import com.tcc.auth.exception.RoleNotFoundException;
import com.tcc.auth.exception.UserDisabledException;
import com.tcc.auth.exception.ValidationException;
import com.tcc.auth.model.Role;
import com.tcc.auth.model.User;
import com.tcc.auth.repository.RoleRepository;
import com.tcc.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Date;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuditService auditService;

    @Mock
    private TokenStorageServiceInterface tokenStorageService;

    @InjectMocks
    private AuthService authService;

    private User testUser;
    private Role testRole;
    private UUID userId;
    private String email;
    private String password;
    private String encodedPassword;
    private String accessToken;
    private String refreshToken;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        email = "test@example.com";
        password = "password123";
        encodedPassword = "$2a$10$encodedPasswordHash";
        accessToken = "access.token.here";
        refreshToken = "refresh.token.here";

        testRole = Role.builder()
                .id(UUID.randomUUID())
                .name("VIEWER")
                .description("Viewer role")
                .build();

        Set<Role> roles = new HashSet<>();
        roles.add(testRole);

        testUser = User.builder()
                .id(userId)
                .email(email)
                .password(encodedPassword)
                .firstName("John")
                .lastName("Doe")
                .enabled(true)
                .roles(roles)
                .build();
    }

    @Test
    @DisplayName("Should login successfully with valid credentials")
    void testLoginSuccess() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        String ipAddress = "192.168.1.1";
        String userAgent = "Mozilla/5.0";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(password, encodedPassword)).thenReturn(true);
        when(jwtService.generateToken(userId, email, any())).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(userId, email)).thenReturn(refreshToken);
        when(jwtService.getExpirationDateFromToken(accessToken)).thenReturn(new Date(System.currentTimeMillis() + 3600000));

        // When
        AuthResponse response = authService.login(request, ipAddress, userAgent);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo(accessToken);
        assertThat(response.getRefreshToken()).isEqualTo(refreshToken);
        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().getEmail()).isEqualTo(email);

        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordEncoder, times(1)).matches(password, encodedPassword);
        verify(jwtService, times(1)).generateToken(eq(userId), eq(email), any());
        verify(jwtService, times(1)).generateRefreshToken(userId, email);
        verify(tokenStorageService, times(1)).saveRefreshToken(eq(userId.toString()), eq(refreshToken), eq(604800L));
        verify(auditService, times(1)).logSuccessfulLogin(userId, ipAddress, userAgent);
    }

    @Test
    @DisplayName("Should throw BadCredentialsException when email does not exist")
    void testLoginEmailNotFound() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail("nonexistent@example.com");
        request.setPassword(password);
        String ipAddress = "192.168.1.1";
        String userAgent = "Mozilla/5.0";

        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> authService.login(request, ipAddress, userAgent))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciales inválidas");

        verify(userRepository, times(1)).findByEmail("nonexistent@example.com");
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateToken(any(), any(), any());
        verify(auditService, never()).logSuccessfulLogin(any(), any(), any());
    }

    @Test
    @DisplayName("Should throw BadCredentialsException when password is incorrect")
    void testLoginWrongPassword() {
        // Given
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword("wrongPassword");
        String ipAddress = "192.168.1.1";
        String userAgent = "Mozilla/5.0";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches("wrongPassword", encodedPassword)).thenReturn(false);

        // When/Then
        assertThatThrownBy(() -> authService.login(request, ipAddress, userAgent))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Credenciales inválidas");

        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordEncoder, times(1)).matches("wrongPassword", encodedPassword);
        verify(auditService, times(1)).logFailedLogin(userId, email, ipAddress, userAgent);
        verify(jwtService, never()).generateToken(any(), any(), any());
    }

    @Test
    @DisplayName("Should throw UserDisabledException when user is disabled")
    void testLoginUserDisabled() {
        // Given
        testUser.setEnabled(false);
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        String ipAddress = "192.168.1.1";
        String userAgent = "Mozilla/5.0";

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(testUser));
        when(passwordEncoder.matches(password, encodedPassword)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> authService.login(request, ipAddress, userAgent))
                .isInstanceOf(UserDisabledException.class)
                .hasMessage("Usuario deshabilitado");

        verify(userRepository, times(1)).findByEmail(email);
        verify(passwordEncoder, times(1)).matches(password, encodedPassword);
        verify(auditService, times(1)).logFailedLogin(userId, email, ipAddress, userAgent);
        verify(jwtService, never()).generateToken(any(), any(), any());
    }

    @Test
    @DisplayName("Should register user successfully")
    void testRegisterSuccess() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setEmail("jane@example.com");
        request.setPassword("password123");
        request.setConfirmPassword("password123");

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(roleRepository.findByName("VIEWER")).thenReturn(Optional.of(testRole));
        when(passwordEncoder.encode("password123")).thenReturn(encodedPassword);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(userId);
            return user;
        });
        when(jwtService.generateToken(any(), any(), any())).thenReturn(accessToken);
        when(jwtService.generateRefreshToken(any(), any())).thenReturn(refreshToken);
        when(jwtService.getExpirationDateFromToken(accessToken)).thenReturn(new Date(System.currentTimeMillis() + 3600000));

        // When
        AuthResponse response = authService.register(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getToken()).isEqualTo(accessToken);
        assertThat(response.getRefreshToken()).isEqualTo(refreshToken);
        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().getEmail()).isEqualTo("jane@example.com");

        verify(userRepository, times(1)).existsByEmail("jane@example.com");
        verify(roleRepository, times(1)).findByName("VIEWER");
        verify(passwordEncoder, times(1)).encode("password123");
        verify(userRepository, times(1)).save(any(User.class));
        verify(jwtService, times(1)).generateToken(any(), any(), any());
        verify(tokenStorageService, times(1)).saveRefreshToken(anyString(), eq(refreshToken), eq(604800L));
    }

    @Test
    @DisplayName("Should throw EmailAlreadyExistsException when email already exists")
    void testRegisterEmailAlreadyExists() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setEmail(email);
        request.setPassword("password123");
        request.setConfirmPassword("password123");

        when(userRepository.existsByEmail(email)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessage("El email ya está registrado");

        verify(userRepository, times(1)).existsByEmail(email);
        verify(roleRepository, never()).findByName(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw ValidationException when passwords do not match")
    void testRegisterPasswordsDoNotMatch() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setEmail("jane@example.com");
        request.setPassword("password123");
        request.setConfirmPassword("differentPassword");

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);

        // When/Then
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Las contraseñas no coinciden");

        verify(userRepository, times(1)).existsByEmail("jane@example.com");
        verify(roleRepository, never()).findByName(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should throw RoleNotFoundException when default role does not exist")
    void testRegisterRoleNotFound() {
        // Given
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Jane");
        request.setLastName("Smith");
        request.setEmail("jane@example.com");
        request.setPassword("password123");
        request.setConfirmPassword("password123");

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(roleRepository.findByName("VIEWER")).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(RoleNotFoundException.class)
                .hasMessage("Rol VIEWER no encontrado");

        verify(userRepository, times(1)).existsByEmail("jane@example.com");
        verify(roleRepository, times(1)).findByName("VIEWER");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Should get current user successfully")
    void testGetCurrentUserSuccess() {
        // Given
        String token = "valid.token";
        when(jwtService.getUserIdFromToken(token)).thenReturn(userId);
        when(userRepository.findByIdWithRoles(userId)).thenReturn(Optional.of(testUser));

        // When
        var userDto = authService.getCurrentUser(token);

        // Then
        assertThat(userDto).isNotNull();
        assertThat(userDto.getEmail()).isEqualTo(email);
        assertThat(userDto.getFirstName()).isEqualTo("John");
        assertThat(userDto.getLastName()).isEqualTo("Doe");

        verify(jwtService, times(1)).getUserIdFromToken(token);
        verify(userRepository, times(1)).findByIdWithRoles(userId);
    }
}


