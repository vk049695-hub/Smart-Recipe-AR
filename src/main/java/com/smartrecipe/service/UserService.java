package com.smartrecipe.service;

import com.smartrecipe.dto.LoginRequest;
import com.smartrecipe.dto.RegisterRequest;
import com.smartrecipe.dto.UserResponseDTO;
import com.smartrecipe.exception.BadRequestException;
import com.smartrecipe.exception.NotFoundException;
import com.smartrecipe.exception.UnauthorizedException;
import com.smartrecipe.model.User;
import com.smartrecipe.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.stereotype.Service;

/**
 * Demo-only user service. Passwords are hashed with SHA-256 which is NOT
 * production-grade (no salt, no work factor). For this college project the
 * table simply fulfils the Users part of the database design.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponseDTO register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this email already exists.");
        }
        User user = new User(request.name().trim(), email, sha256(request.password()));
        User saved = userRepository.save(user);
        return new UserResponseDTO(saved.getId(), saved.getName(), saved.getEmail());
    }

    public UserResponseDTO login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));
        if (!sha256(request.password()).equals(user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password.");
        }
        return new UserResponseDTO(user.getId(), user.getName(), user.getEmail());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
