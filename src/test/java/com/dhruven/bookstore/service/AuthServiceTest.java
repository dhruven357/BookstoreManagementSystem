
package com.dhruven.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import com.dhruven.bookstore.dto.LoginRequest;
import com.dhruven.bookstore.dto.LoginResponse;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.repository.UserRepository;
import com.dhruven.bookstore.security.JwtService;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest
{
    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private LoginRequest request;

    private User user;

    private String mockToken;

    @BeforeEach
    void setUp()
    {
        request = new LoginRequest();

        request.setEmail("dhruven@example.com");
        request.setPassword("TestPassword123");

        user = new User();

        user.setId(1L);
        user.setName("Dhruven Bhatol");
        user.setEmail("dhruven@example.com");
        user.setPassword("mock-encoded-password");
        user.setRole(Role.CUSTOMER);

        mockToken = "mock-jwt-token";
    }

    // Helper method for successful authentication

    private void mockSuccessfulLogin()
    {
        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(
                        new UsernamePasswordAuthenticationToken(
                                user.getEmail(),
                                null,
                                java.util.List.of()
                        )
                );

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken(user.getEmail()))
                .thenReturn(mockToken);
    }

    // 1. Test Successful Customer Login

    @Test
    void testCustomerLoginSuccessfully()
    {
        // Arrange
        mockSuccessfulLogin();

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Dhruven Bhatol", response.getName());
        assertEquals("dhruven@example.com", response.getEmail());
        assertEquals(Role.CUSTOMER, response.getRole());
        assertEquals(mockToken, response.getToken());
        assertEquals("Bearer", response.getTokenType());

        verify(authenticationManager, times(1))
                .authenticate(
                        any(UsernamePasswordAuthenticationToken.class)
                );

        verify(userRepository, times(1))
                .findByEmail(user.getEmail());

        verify(jwtService, times(1))
                .generateToken(user.getEmail());
    }

    // 2. Test Successful Admin Login

    @Test
    void testAdminLoginSuccessfully()
    {
        // Arrange
        request.setEmail("admin@example.com");

        user.setId(3L);
        user.setName("Admin");
        user.setEmail("admin@example.com");
        user.setRole(Role.ADMIN);

        mockSuccessfulLogin();

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertEquals(3L, response.getId());
        assertEquals("Admin", response.getName());
        assertEquals("admin@example.com", response.getEmail());
        assertEquals(Role.ADMIN, response.getRole());
        assertEquals(mockToken, response.getToken());
        assertEquals("Bearer", response.getTokenType());

        verify(jwtService, times(1))
                .generateToken("admin@example.com");
    }

    // 3. Test Login with Incorrect Password

    @Test
    void testLoginWithInvalidPassword()
    {
        // Arrange
        request.setPassword("WrongPassword");

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        // Act and Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(authenticationManager, times(1))
                .authenticate(
                        any(UsernamePasswordAuthenticationToken.class)
                );

        verifyNoInteractions(userRepository, jwtService);
    }

    // 4. Test Login with Unregistered Email

    @Test
    void testLoginWithUnknownEmail()
    {
        // Arrange
        request.setEmail("unknown@example.com");

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        // Act and Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(userRepository);

        verify(jwtService, never())
                .generateToken(anyString());
    }

    // 5. Test Email Normalization

    @Test
    void testLoginEmailNormalization()
    {
        // Arrange
        request.setEmail("  DHRUVEN@EXAMPLE.COM  ");

        mockSuccessfulLogin();

        // Act
        LoginResponse response = authService.login(request);

        // Capture authentication request
        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(
                        UsernamePasswordAuthenticationToken.class
                );

        verify(authenticationManager)
                .authenticate(captor.capture());

        UsernamePasswordAuthenticationToken authentication =
                captor.getValue();

        // Assert
        assertEquals(
                "dhruven@example.com",
                authentication.getName()
        );

        assertEquals(
                request.getPassword(),
                authentication.getCredentials()
        );

        assertEquals(
                "dhruven@example.com",
                response.getEmail()
        );

        verify(userRepository)
                .findByEmail("dhruven@example.com");

        verify(jwtService)
                .generateToken("dhruven@example.com");
    }

    // 6. Test JWT Token Generation

    @Test
    void testJwtTokenGeneration()
    {
        // Arrange
        mockSuccessfulLogin();

        // Act
        LoginResponse response = authService.login(request);

        // Assert
        assertNotNull(response.getToken());

        assertEquals(
                mockToken,
                response.getToken()
        );

        assertEquals(
                "Bearer",
                response.getTokenType()
        );

        verify(jwtService, times(1))
                .generateToken(user.getEmail());
    }

    // 7. Test Password Exceeding BCrypt Byte Limit

    @Test
    void testLoginPasswordExceedsMaximumByteLength()
    {
        // Arrange
        // 30 characters = 90 UTF-8 bytes
        request.setPassword("\u20AC".repeat(30));

        // Act and Assert
        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verifyNoInteractions(
                authenticationManager,
                userRepository,
                jwtService
        );
    }
}
