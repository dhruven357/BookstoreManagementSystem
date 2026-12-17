
package com.dhruven.bookstore.security;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Base64;
import java.util.Date;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.ExpiredJwtException;

public class JwtServiceTest
{
    private JwtService jwtService;

    private UserDetails userDetails;

    private String secret;

    private final String email = "dhruven@example.com";

    @BeforeEach
    void setUp()
    {
        jwtService = new JwtService();

        // Test-only secret key
        secret = Base64.getEncoder().encodeToString(
                "bookstore-test-secret-key-1234567890"
                        .getBytes(StandardCharsets.UTF_8)
        );

        ReflectionTestUtils.setField(
                jwtService, "secretKey", secret
        );

        ReflectionTestUtils.setField(
                jwtService, "expiration", 3600000L
        );

        userDetails = User.withUsername(email)
                .password("mock-password")
                .roles("CUSTOMER")
                .build();
    }

    // 1. Test JWT Token Generation

    @Test
    void testGenerateToken()
    {
        String token = jwtService.generateToken(email);

        assertNotNull(token);
        assertFalse(token.isBlank());

        assertEquals(3, token.split("\\.").length);
    }

    // 2. Test Extract Username

    @Test
    void testExtractUsername()
    {
        String token = jwtService.generateToken(email);

        String username =
                jwtService.extractUsername(token);

        assertEquals(email, username);
    }

    // 3. Test Extract Expiration Date

    @Test
    void testExtractExpiration()
    {
        String token = jwtService.generateToken(email);

        Date expiration =
                jwtService.extractExpiration(token);

        assertNotNull(expiration);

        assertTrue(expiration.after(new Date()));
    }

    // 4. Test Valid JWT Token

    @Test
    void testValidToken()
    {
        String token = jwtService.generateToken(email);

        boolean valid = jwtService.isTokenValid(
                token, userDetails
        );

        assertTrue(valid);
    }

    // 5. Test Token with Different Username

    @Test
    void testTokenWithDifferentUsername()
    {
        String token = jwtService.generateToken(email);

        UserDetails anotherUser = User
                .withUsername("rahul@example.com")
                .password("mock-password")
                .roles("CUSTOMER")
                .build();

        boolean valid = jwtService.isTokenValid(
                token, anotherUser
        );

        assertFalse(valid);
    }

    // 6. Test Expired JWT Token

    @Test
    void testExpiredToken()
    {
        ReflectionTestUtils.setField(
                jwtService, "expiration", -60000L
        );

        String expiredToken =
                jwtService.generateToken(email);

        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.extractUsername(expiredToken)
        );
    }

    // 7. Test Invalid JWT Token

    @Test
    void testInvalidToken()
    {
        String invalidToken = "invalid-jwt-token";

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUsername(invalidToken)
        );
    }

    // 8. Test Empty JWT Token

    @Test
    void testEmptyToken()
    {
        assertThrows(
                IllegalArgumentException.class,
                () -> jwtService.extractUsername("")
        );
    }

    // 9. Test Token Signed with Different Secret

    @Test
    void testInvalidTokenSignature()
    {
        String token = jwtService.generateToken(email);

        String differentSecret =
                Base64.getEncoder().encodeToString(
                        "different-test-secret-key-9876543210"
                                .getBytes(StandardCharsets.UTF_8)
                );

        ReflectionTestUtils.setField(
                jwtService, "secretKey", differentSecret
        );

        assertThrows(
                JwtException.class,
                () -> jwtService.extractUsername(token)
        );
    }

    // 10. Test Admin JWT Token

    @Test
    void testAdminToken()
    {
        String adminEmail = "admin@example.com";

        UserDetails adminDetails = User
                .withUsername(adminEmail)
                .password("mock-password")
                .roles("ADMIN")
                .build();

        String token =
                jwtService.generateToken(adminEmail);

        assertEquals(
                adminEmail,
                jwtService.extractUsername(token)
        );

        assertTrue(
                jwtService.isTokenValid(token, adminDetails)
        );
    }
}
