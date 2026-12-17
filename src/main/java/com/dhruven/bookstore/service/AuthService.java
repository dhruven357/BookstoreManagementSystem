package com.dhruven.bookstore.service;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;

import com.dhruven.bookstore.dto.LoginRequest;
import com.dhruven.bookstore.dto.LoginResponse;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.repository.UserRepository;
import com.dhruven.bookstore.security.JwtService;

@Service
public class AuthService
{
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService)
    {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request)
    {
        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Validate password byte length
        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72)
        {
            throw new BadCredentialsException(
                    "Invalid email or password");
        }

        // Authenticate user
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()
                )
        );

        // Retrieve user from database
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email or password"));

        // Generate JWT token
        String token = jwtService.generateToken(user.getEmail());

        // Return login response
        return new LoginResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );
    }
}