package com.lms.library_management.service;

import com.lms.library_management.dto.UserDTO;
import com.lms.library_management.dto.UserResponseDTO;
import com.lms.library_management.entity.User;

import java.util.List;

public interface UserService {

    // Register new user
    UserResponseDTO register(UserDTO dto);

    // Get user profile
    UserResponseDTO getUserProfile(String username);

    // Get all users (Admin)
    List<UserResponseDTO> getAllUsers();

    // Update user profile
    UserResponseDTO updateProfile(String username, UserDTO dto);

    // Deactivate user (Admin - soft delete)
    void deactivateUser(String username);
}