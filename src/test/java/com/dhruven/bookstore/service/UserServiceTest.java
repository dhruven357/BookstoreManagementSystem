
package com.dhruven.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.dhruven.bookstore.dto.RegisterRequest;
import com.dhruven.bookstore.dto.UserResponse;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.exception.DuplicateEmailException;
import com.dhruven.bookstore.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest
{
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private RegisterRequest request;

    private String encodedPassword;

    @BeforeEach
    void setUp()
    {
        request = new RegisterRequest();

        request.setName("Dhruven Bhatol");
        request.setEmail("dhruven@example.com");
        request.setPassword("TestPassword123");

        encodedPassword = new BCryptPasswordEncoder()
                .encode(request.getPassword());
    }

    // Helper method for successful registration

    private void mockSuccessfulRegistration()
    {
        when(userRepository.existsByEmail("dhruven@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn(encodedPassword);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {

                    User user = invocation.getArgument(0);

                    user.setId(1L);

                    return user;
                });
    }

    // 1. Test Successful Customer Registration

    @Test
    void testRegisterUserSuccessfully()
    {
        // Arrange
        mockSuccessfulRegistration();

        // Act
        UserResponse response = userService.registerUser(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Dhruven Bhatol", response.getName());
        assertEquals("dhruven@example.com", response.getEmail());
        assertEquals(Role.CUSTOMER, response.getRole());

        verify(userRepository, times(1))
                .existsByEmail("dhruven@example.com");

        verify(passwordEncoder, times(1))
                .encode(request.getPassword());

        verify(userRepository, times(1))
                .save(any(User.class));
    }

    // 2. Test Duplicate Email Exception

    @Test
    void testRegisterUserDuplicateEmail()
    {
        // Arrange
        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        // Act and Assert
        assertThrows(
                DuplicateEmailException.class,
                () -> userService.registerUser(request)
        );

        verify(userRepository, times(1))
                .existsByEmail(request.getEmail());

        verify(passwordEncoder, never())
                .encode(any(CharSequence.class));

        verify(userRepository, never())
                .save(any(User.class));
    }

    // 3. Test Password Encryption

    @Test
    void testPasswordIsEncoded()
    {
        // Arrange
        mockSuccessfulRegistration();

        // Act
        userService.registerUser(request);

        // Capture saved user
        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        // Assert
        assertNotNull(savedUser.getPassword());

        assertNotEquals(
                request.getPassword(),
                savedUser.getPassword()
        );

        assertEquals(
                encodedPassword,
                savedUser.getPassword()
        );

        verify(passwordEncoder, times(1))
                .encode(request.getPassword());
    }

    // 4. Test Default Customer Role

    @Test
    void testDefaultCustomerRole()
    {
        // Arrange
        mockSuccessfulRegistration();

        // Act
        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        // Assert
        assertEquals(Role.CUSTOMER, savedUser.getRole());

        assertEquals(Role.CUSTOMER, response.getRole());
    }

    // 5. Test Email Normalization

    @Test
    void testEmailNormalization()
    {
        // Arrange
        request.setEmail("  DHRUVEN@EXAMPLE.COM  ");

        mockSuccessfulRegistration();

        // Act
        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        // Assert
        assertEquals(
                "dhruven@example.com",
                savedUser.getEmail()
        );

        assertEquals(
                "dhruven@example.com",
                response.getEmail()
        );

        verify(userRepository)
                .existsByEmail("dhruven@example.com");
    }

    // 6. Test Name Trimming

    @Test
    void testNameTrimming()
    {
        // Arrange
        request.setName("  Dhruven Bhatol  ");

        mockSuccessfulRegistration();

        // Act
        UserResponse response = userService.registerUser(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        // Assert
        assertEquals("Dhruven Bhatol", savedUser.getName());

        assertEquals("Dhruven Bhatol", response.getName());
    }

    // 7. Test Password Exceeding BCrypt Byte Limit

    @Test
    void testPasswordExceedsMaximumByteLength()
    {
        // Arrange
        // 30 characters, but 90 UTF-8 bytes
        request.setPassword("\u20AC".repeat(30));

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);

        // Act and Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> userService.registerUser(request)
        );

        verify(passwordEncoder, never())
                .encode(any(CharSequence.class));

        verify(userRepository, never())
                .save(any(User.class));
    }
}
