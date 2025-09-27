package com.iotsecurity;

import com.iotsecurity.infrastructure.security.JwtService;
import com.iotsecurity.infrastructure.security.RateLimitingService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class SecurityTest {

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RateLimitingService rateLimitingService;

    private UserDetails createTestUser(String username) {
        return User.builder()
                .username(username)
                .password("password")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();
    }

    @Test
    void testJwtTokenGeneration() {
        UserDetails userDetails = createTestUser("testuser");
        String token = jwtService.generateToken(userDetails);

        assertNotNull(token);
        assertTrue(token.length() > 0);
        assertEquals("testuser", jwtService.extractUsername(token));
    }

    @Test
    void testJwtTokenValidation() {
        UserDetails userDetails = createTestUser("testuser");
        UserDetails differentUser = createTestUser("differentuser");
        String token = jwtService.generateToken(userDetails);

        assertTrue(jwtService.isTokenValid(token, userDetails));
        assertFalse(jwtService.isTokenValid(token, differentUser));
    }

    @Test
    void testJwtTokenValidationWithoutUserDetails() {
        UserDetails userDetails = createTestUser("testuser");
        String token = jwtService.generateToken(userDetails);

        // Test the overloaded method that only requires token
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void testRateLimiting() {
        String clientId = "test-client";

        // Should allow initial requests
        assertTrue(rateLimitingService.isAllowed(clientId));

        // Test rate limiting by exceeding the limit
        for (int i = 0; i < 105; i++) {
            rateLimitingService.isAllowed(clientId);
        }

        // Should be rate limited after exceeding 100 requests
        assertFalse(rateLimitingService.isAllowed(clientId));
    }

    @Test
    void testInvalidJwtToken() {
        String invalidToken = "invalid.jwt.token";

        assertThrows(Exception.class, () -> {
            jwtService.extractUsername(invalidToken);
        });
    }
}