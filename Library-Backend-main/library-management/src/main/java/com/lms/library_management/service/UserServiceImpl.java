package com.lms.library_management.service;

import com.lms.library_management.dto.UserDTO;
import com.lms.library_management.dto.UserResponseDTO;
import com.lms.library_management.entity.Role;
import com.lms.library_management.entity.User;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    public UserResponseDTO register(UserDTO dto) {

        // Step 1 - Check email already exists
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new CustomException("Email already registered");
        }

        // Step 2 - Check username already exists
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new CustomException("Username already taken");
        }

        // Step 3 - Create user
        User user = new User();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setUsername(dto.getUsername());
        user.setPhone(dto.getPhone());
        user.setJoinedDate(LocalDate.now());
        user.setActive(true);

        // Step 4 - Encrypt password
        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        // Public registration must never grant elevated privileges.
        user.setRole(Role.USER);

        // Step 6 - Save and return
        User saved = userRepository.save(user);
        return mapToDTO(saved);
    }

    @Override
    public UserResponseDTO getUserProfile(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new CustomException("User not found"));
        return mapToDTO(user);
    }

    @Override
    public List<UserResponseDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    public UserResponseDTO updateProfile(String username, UserDTO dto) {

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new CustomException("User not found"));

        // Update only provided fields
        if (dto.getName() != null) user.setName(dto.getName());
        if (dto.getPhone() != null) user.setPhone(dto.getPhone());

        // If password update requested
        if (dto.getPassword() != null && !dto.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        return mapToDTO(userRepository.save(user));
    }

    @Override
    public void deactivateUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new CustomException("User not found"));

        user.setActive(false);
        userRepository.save(user);
    }

    // Helper method - converts User entity to UserResponseDTO
    private UserResponseDTO mapToDTO(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setUsername(user.getUsername());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole().name());
        dto.setJoinedDate(user.getJoinedDate());
        dto.setActive(user.isActive());
        return dto;
    }
}
