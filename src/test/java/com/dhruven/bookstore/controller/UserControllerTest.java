
package com.dhruven.bookstore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.dhruven.bookstore.dto.RegisterRequest;
import com.dhruven.bookstore.dto.UserResponse;
import com.dhruven.bookstore.dto.LoginRequest;
import com.dhruven.bookstore.dto.LoginResponse;

import com.dhruven.bookstore.entity.Role;

import com.dhruven.bookstore.service.UserService;
import com.dhruven.bookstore.service.AuthService;

import com.dhruven.bookstore.exception.DuplicateEmailException;
import com.dhruven.bookstore.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
public class UserControllerTest
{
    @Mock
    private UserService userService;

    @Mock
    private AuthService authService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    private UserResponse userResponse;
    private LoginResponse loginResponse;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders
                .standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();

        // Registration request
        registerRequest = new RegisterRequest();

        registerRequest.setName("Dhruven Bhatol");
        registerRequest.setEmail("dhruven@example.com");
        registerRequest.setPassword("TestPassword123");

        // Registration response
        userResponse = new UserResponse(
                1L,
                "Dhruven Bhatol",
                "dhruven@example.com",
                Role.CUSTOMER
        );

        // Login request
        loginRequest = new LoginRequest();

        loginRequest.setEmail("dhruven@example.com");
        loginRequest.setPassword("TestPassword123");

        // Login response
        loginResponse = new LoginResponse(
                "mock-jwt-token",
                1L,
                "Dhruven Bhatol",
                "dhruven@example.com",
                Role.CUSTOMER
        );
    }

    // 1. Test Successful Customer Registration

    @Test
    void testRegisterUserSuccessfully() throws Exception
    {
        when(userService.registerUser(any(RegisterRequest.class)))
                .thenReturn(userResponse);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Dhruven Bhatol"))
                .andExpect(jsonPath("$.email")
                        .value("dhruven@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(userService)
                .registerUser(any(RegisterRequest.class));

        verifyNoInteractions(authService);
    }

    // 2. Test Duplicate Email Registration

    @Test
    void testRegisterDuplicateEmail() throws Exception
    {
        when(userService.registerUser(any(RegisterRequest.class)))
                .thenThrow(new DuplicateEmailException(
                        "Email already exists!"
                ));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Email already exists!"));
    }

    // 3. Test Registration with Blank Name

    @Test
    void testRegisterWithBlankName() throws Exception
    {
        registerRequest.setName("");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 4. Test Registration with Invalid Email

    @Test
    void testRegisterWithInvalidEmail() throws Exception
    {
        registerRequest.setEmail("invalid-email");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 5. Test Registration with Short Password

    @Test
    void testRegisterWithShortPassword() throws Exception
    {
        registerRequest.setPassword("12345");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 6. Test Registration with Missing Password

    @Test
    void testRegisterWithMissingPassword() throws Exception
    {
        registerRequest.setPassword(null);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 7. Test Registration with Excessive Name Length

    @Test
    void testRegisterWithLongName() throws Exception
    {
        registerRequest.setName("A".repeat(101));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 8. Test Registration with Excessive Password Length

    @Test
    void testRegisterWithLongPassword() throws Exception
    {
        registerRequest.setPassword("A".repeat(73));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        registerRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 9. Test Registration with Invalid JSON

    @Test
    void testRegisterWithInvalidJson() throws Exception
    {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json}"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    // 10. Test Successful Customer Login

    @Test
    void testCustomerLoginSuccessfully() throws Exception
    {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(loginResponse);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token")
                        .value("mock-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Dhruven Bhatol"))
                .andExpect(jsonPath("$.email")
                        .value("dhruven@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        verify(authService).login(any(LoginRequest.class));

        verifyNoInteractions(userService);
    }

    // 11. Test Successful Admin Login

    @Test
    void testAdminLoginSuccessfully() throws Exception
    {
        loginRequest.setEmail("admin@example.com");

        LoginResponse adminResponse = new LoginResponse(
                "mock-admin-jwt-token",
                3L,
                "Admin",
                "admin@example.com",
                Role.ADMIN
        );

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(adminResponse);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token")
                        .value("mock-admin-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.email")
                        .value("admin@example.com"));
    }

    // 12. Test Login with Incorrect Password

    @Test
    void testLoginWithInvalidPassword() throws Exception
    {
        loginRequest.setPassword("WrongPassword");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException(
                        "Invalid email or password"
                ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    // 13. Test Login with Unknown Email

    @Test
    void testLoginWithUnknownEmail() throws Exception
    {
        loginRequest.setEmail("unknown@example.com");

        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new BadCredentialsException(
                        "Invalid email or password"
                ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"));
    }

    // 14. Test Login with Blank Email

    @Test
    void testLoginWithBlankEmail() throws Exception
    {
        loginRequest.setEmail("");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 15. Test Login with Invalid Email Format

    @Test
    void testLoginWithInvalidEmail() throws Exception
    {
        loginRequest.setEmail("invalid-email");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 16. Test Login with Blank Password

    @Test
    void testLoginWithBlankPassword() throws Exception
    {
        loginRequest.setPassword("");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 17. Test Login with Missing Password

    @Test
    void testLoginWithMissingPassword() throws Exception
    {
        loginRequest.setPassword(null);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 18. Test Login with Excessive Password Length

    @Test
    void testLoginWithLongPassword() throws Exception
    {
        loginRequest.setPassword("A".repeat(73));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        loginRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 19. Test Login with Invalid JSON

    @Test
    void testLoginWithInvalidJson() throws Exception
    {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json}"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }

    // 20. Test Login with Empty Request Body

    @Test
    void testLoginWithEmptyRequestBody() throws Exception
    {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(authService);
    }
}
