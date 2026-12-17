
package com.dhruven.bookstore.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dhruven.bookstore.dto.RegisterRequest;
import com.dhruven.bookstore.dto.UserResponse;
import com.dhruven.bookstore.dto.LoginRequest;
import com.dhruven.bookstore.dto.LoginResponse;

import com.dhruven.bookstore.service.UserService;
import com.dhruven.bookstore.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(
    name = "Authentication Management",
    description = "APIs for user registration and JWT authentication"
)
public class UserController
{
    private final UserService userService;
    private final AuthService authService;

    public UserController(
            UserService userService,
            AuthService authService)
    {
        this.userService = userService;
        this.authService = authService;
    }

    // 1. User Registration

    @Operation(
        summary = "Register a new customer",
        description = "Create a new customer account with name, email and password"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Customer registered successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid registration details"),
        @ApiResponse(responseCode = "409", description = "Email already registered")
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest request)
    {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(userService.registerUser(request));
    }

    // 2. User Login

    @Operation(
        summary = "Login user",
        description = "Authenticate an admin or customer and generate a JWT access token"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Login successful and JWT generated"),
        @ApiResponse(responseCode = "400", description = "Invalid login request"),
        @ApiResponse(responseCode = "401", description = "Invalid email or password")
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request)
    {
        return ResponseEntity.ok(
                authService.login(request)
        );
    }
}
