package com.dhruven.bookstore.service;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.repository.UserRepository;
import com.dhruven.bookstore.dto.RegisterRequest;
import com.dhruven.bookstore.dto.UserResponse;
import com.dhruven.bookstore.exception.DuplicateEmailException;

@Service
public class UserService
{
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder)
    {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse registerUser(RegisterRequest request)
    {
        String email = request.getEmail()
                              .trim()
                              .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email))
        {
            throw new DuplicateEmailException(
                    "Email already exists!");
        }

        if (request.getPassword()
                   .getBytes(StandardCharsets.UTF_8).length > 72)
        {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 bytes");
        }

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.CUSTOMER);

        User savedUser = userRepository.save(user);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole());
    }
}