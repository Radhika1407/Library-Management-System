package com.lms.library_management.dto;

import lombok.Data;

@Data
public class UserDTO {

    private String name;
    private String email;
    private String username;
    private String password;
    private String phone;
    private String role; // ADMIN or USER
}