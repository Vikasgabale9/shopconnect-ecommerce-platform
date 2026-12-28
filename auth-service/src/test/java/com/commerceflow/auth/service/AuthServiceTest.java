package com.commerceflow.auth.service;

import com.commerceflow.auth.domain.UserAccount;
import com.commerceflow.auth.dto.LoginRequest;
import com.commerceflow.auth.dto.RegisterRequest;
import com.commerceflow.auth.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    @Test
    void registrationStoresBcryptHashAndCustomerRole() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        when(repository.existsByEmailIgnoreCase("customer@example.com")).thenReturn(false);
        AuthService service = new AuthService(repository, encoder, mock(JwtEncoder.class), 900);
        service.register(new RegisterRequest("Customer@Example.com", "correct-horse-battery"));
        verify(repository).save(argThat(account ->
            account.getEmail().equals("customer@example.com")
                && account.getRole().equals("CUSTOMER")
                && account.getPasswordHash().startsWith("$2")
                && encoder.matches("correct-horse-battery", account.getPasswordHash())));
    }

    @Test
    void loginReturnsBearerTokenForValidCredentials() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        UserAccount account = new UserAccount("customer@example.com",
                encoder.encode("correct-horse-battery"), "CUSTOMER");
        ReflectionTestUtils.setField(account, "id", java.util.UUID.randomUUID());
        when(repository.findByEmailIgnoreCase("customer@example.com")).thenReturn(Optional.of(account));
        JwtEncoder jwtEncoder = mock(JwtEncoder.class);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(
            Jwt.withTokenValue("signed-token").header("alg", "HS256")
                .claim("sub", "customer@example.com")
                .issuedAt(java.time.Instant.now())
                .expiresAt(java.time.Instant.now().plusSeconds(900)).build());
        AuthService service = new AuthService(repository, encoder, jwtEncoder, 900);
        var response = service.login(new LoginRequest("customer@example.com", "correct-horse-battery"));
        assertEquals("signed-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("CUSTOMER", response.role());
        assertTrue(response.expiresAt().isAfter(java.time.Instant.now()));
    }

    @Test
    void loginRejectsWrongPassword() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
        UserAccount account = new UserAccount("customer@example.com",
                encoder.encode("right-password-123"), "CUSTOMER");
        ReflectionTestUtils.setField(account, "id", java.util.UUID.randomUUID());
        when(repository.findByEmailIgnoreCase("customer@example.com")).thenReturn(Optional.of(account));
        AuthService service = new AuthService(repository, encoder, mock(JwtEncoder.class), 900);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> service.login(new LoginRequest("customer@example.com", "wrong-password")));
    }
}
