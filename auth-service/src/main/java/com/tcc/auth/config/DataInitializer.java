package com.tcc.auth.config;

import com.tcc.auth.model.Role;
import com.tcc.auth.model.User;
import com.tcc.auth.repository.RoleRepository;
import com.tcc.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.create-default-admin:false}")
    private boolean createDefaultAdmin;

    @Value("${app.default-admin.email:admin@tcc.com}")
    private String defaultAdminEmail;

    @Value("${app.default-admin.password:Admin123!}")
    private String defaultAdminPassword;

    @Override
    public void run(String... args) {
        initializeRoles();
        if (createDefaultAdmin) {
            initializeDefaultAdmin();
        }
    }

    private void initializeRoles() {
        String[] roleNames = {"ADMIN", "PROJECT_MANAGER", "TEAM_LEAD", "DEVELOPER", "VIEWER"};
        
        for (String roleName : roleNames) {
            if (!roleRepository.findByName(roleName).isPresent()) {
                Role role = Role.builder()
                        .name(roleName)
                        .description("Rol " + roleName)
                        .build();
                roleRepository.save(role);
                log.info("Rol creado: {}", roleName);
            }
        }
    }

    private void initializeDefaultAdmin() {
        if (userRepository.existsByEmail(defaultAdminEmail)) {
            log.info("Usuario admin por defecto ya existe: {}", defaultAdminEmail);
            return;
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new RuntimeException("Rol ADMIN no encontrado. Asegúrate de que los roles se inicialicen primero."));

        User adminUser = User.builder()
                .email(defaultAdminEmail)
                .password(passwordEncoder.encode(defaultAdminPassword))
                .firstName("Admin")
                .lastName("Usuario")
                .enabled(true)
                .roles(new HashSet<>(Set.of(adminRole)))
                .build();

        userRepository.save(adminUser);
        log.warn("═══════════════════════════════════════════════════════════════");
        log.warn("⚠️  USUARIO ADMIN POR DEFECTO CREADO");
        log.warn("   Email: {}", defaultAdminEmail);
        log.warn("   Password: {}", defaultAdminPassword);
        log.warn("   ⚠️  CAMBIAR LA CONTRASEÑA EN PRODUCCIÓN");
        log.warn("═══════════════════════════════════════════════════════════════");
    }
}

