package com.lms.library_management.controller;

import com.lms.library_management.dto.UserDTO;
import com.lms.library_management.dto.UserResponseDTO;
import com.lms.library_management.service.UserService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Register new user
    @PostMapping("/register")
    public UserResponseDTO register(@RequestBody UserDTO dto) {
        return userService.register(dto);
    }

    // Get user profile
    @GetMapping("/profile/{username}")
    public UserResponseDTO getProfile(@PathVariable String username, Principal principal) {
        return userService.getUserProfile(principal.getName());
    }

    // Update profile
    @PutMapping("/profile/{username}")
    public UserResponseDTO updateProfile(
            @PathVariable String username,
            @RequestBody UserDTO dto, Principal principal) {
        return userService.updateProfile(principal.getName(), dto);
    }

    // Admin - get all users
    @GetMapping("/admin/all")
    public List<UserResponseDTO> getAllUsers() {
        return userService.getAllUsers();
    }

    // Admin - deactivate user
    @DeleteMapping("/admin/deactivate/{username}")
    public String deactivateUser(@PathVariable String username) {
        userService.deactivateUser(username);
        return "User deactivated successfully";
    }
}
