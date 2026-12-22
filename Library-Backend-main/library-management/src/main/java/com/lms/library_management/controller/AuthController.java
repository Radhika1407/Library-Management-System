package com.lms.library_management.controller;

import com.lms.library_management.dto.LoginDTO;
import com.lms.library_management.dto.UserDTO;
import com.lms.library_management.dto.UserResponseDTO;
import com.lms.library_management.entity.User;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.UserRepository;
import com.lms.library_management.security.JwtUtil;
import com.lms.library_management.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthController(UserService userService,
                          UserRepository userRepository,
                          JwtUtil jwtUtil) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    // REGISTER
    @PostMapping("/register")
    public UserResponseDTO register(@RequestBody UserDTO dto) {
        return userService.register(dto);
    }

    // LOGIN
    @PostMapping("/login")
    public Map<String, String> login(@RequestBody LoginDTO dto) {

        // Step 1 - Find user by username
        User user = userRepository.findByUsername(dto.getUsername())
                .orElseThrow(() -> new CustomException("User not found"));

        // Step 2 - Check if user is active
        if (!user.isActive()) {
            throw new CustomException("Your account is deactivated");
        }

        // Step 3 - Verify password
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new CustomException("Invalid password");
        }

        // Step 4 - Generate JWT token
        String token = jwtUtil.generateToken(
                user.getUsername(),
                user.getRole().name()
        );

        // Step 5 - Return token + user info
        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("username", user.getUsername());
        response.put("role", user.getRole().name());
        response.put("message", "Login successful");

        return response;
    }
}