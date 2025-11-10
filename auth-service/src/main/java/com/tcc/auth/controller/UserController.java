package com.tcc.auth.controller;

import com.tcc.auth.dto.UpdateUserRequest;
import com.tcc.auth.dto.UserDto;
import com.tcc.auth.model.User;
import com.tcc.auth.repository.UserRepository;
import com.tcc.auth.service.AuthService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final AuthService authService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('PROJECT_MANAGER')")
    @Transactional(readOnly = true)
    public ResponseEntity<List<UserDto>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        // Los roles están configurados como EAGER, por lo que se cargan automáticamente
        Page<User> users = userRepository.findAll(pageable);
        
        // Mapear a DTOs dentro de la transacción para asegurar que los roles estén cargados
        List<UserDto> userDtos = users.getContent().stream()
                .map(this::mapToUserDto)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(userDtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return ResponseEntity.ok(mapToUserDto(user));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasRole('PROJECT_MANAGER') and #id == authentication.principal.id)")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        UserDto updated = authService.updateUser(id, request);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID id,
            @RequestBody AssignRoleRequest request) {
        authService.assignRole(id, request.getRole());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/roles/{roleName}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeRole(
            @PathVariable UUID id,
            @PathVariable String roleName) {
        authService.removeRole(id, roleName);
        return ResponseEntity.ok().build();
    }

    private UserDto mapToUserDto(User user) {
        return authService.mapToUserDto(user);
    }

    @Getter
    @Setter
    public static class AssignRoleRequest {
        private String role;
    }
}

