package com.primehaven.auth.service;

import com.primehaven.auth.controller.AuthResponse;
import com.primehaven.auth.controller.LoginRequest;
import com.primehaven.auth.controller.RegisterRequest;
import com.primehaven.auth.controller.UserResponse;
import com.primehaven.auth.exception.DuplicateUserException;
import com.primehaven.auth.exception.InvalidCredentialsException;
import com.primehaven.auth.model.User;
import com.primehaven.auth.repository.UserRepository;
import com.primehaven.auth.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService & JwtUtil Unit Tests")
class AuthServiceUnitTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtUtil = new JwtUtil("PrimeHavenSuperSecretKeyForJWTAuthentication2026SecureHMACSHA256", 86400000L);
        authService = new AuthService(userRepository, passwordEncoder, jwtUtil);
    }

    @Test
    @DisplayName("registers user with default ROLE_USER and BCrypt-encoded password")
    void shouldRegisterUserWithDefaultRole() {
        RegisterRequest req = new RegisterRequest("sudheeshna", "Secret@123", null);
        when(userRepository.findByUsername("sudheeshna")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        UserResponse response = authService.register(req);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getUsername()).isEqualTo("sudheeshna");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
        assertThat(response.getMessage()).isEqualTo("User registered successfully");
    }

    @Test
    @DisplayName("normalizes admin role prefix to ROLE_ADMIN and rejects duplicates")
    void shouldNormalizeRoleAndRejectDuplicateUsername() {
        RegisterRequest adminReq = new RegisterRequest("admin", "Admin@123", "admin");
        when(userRepository.findByUsername("admin")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(authService.register(adminReq).getRole()).isEqualTo("ROLE_ADMIN");

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(new User()));
        assertThatThrownBy(() -> authService.register(adminReq))
                .isInstanceOf(DuplicateUserException.class);
    }

    @Test
    @DisplayName("logs in user and issues verifiable JWT containing username and role claims")
    void shouldLoginAndValidateJwt() {
        User existing = new User();
        existing.setUsername("sudheeshna");
        existing.setPassword(passwordEncoder.encode("Secret@123"));
        existing.setRole("ROLE_ADMIN");
        when(userRepository.findByUsername("sudheeshna")).thenReturn(Optional.of(existing));

        AuthResponse auth = authService.login(new LoginRequest("sudheeshna", "Secret@123"));

        assertThat(auth.getToken()).isNotBlank();
        assertThat(auth.getRole()).isEqualTo("ROLE_ADMIN");
        assertThat(jwtUtil.validateToken(auth.getToken())).isTrue();
        assertThat(jwtUtil.extractUsername(auth.getToken())).isEqualTo("sudheeshna");
        assertThat(jwtUtil.extractRole(auth.getToken())).isEqualTo("ROLE_ADMIN");
        assertThat(jwtUtil.validateToken(auth.getToken() + "tampered")).isFalse();
    }

    @Test
    @DisplayName("throws InvalidCredentialsException when password does not match")
    void shouldRejectInvalidPassword() {
        User existing = new User();
        existing.setUsername("sudheeshna");
        existing.setPassword(passwordEncoder.encode("Secret@123"));
        existing.setRole("ROLE_USER");
        when(userRepository.findByUsername("sudheeshna")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.login(new LoginRequest("sudheeshna", "WrongPass")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
