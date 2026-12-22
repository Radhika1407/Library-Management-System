package com.lms.library_management.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class UserResponseDTO {

    private Long id;
    private String name;
    private String email;
    private String username;
    private String phone;
    private String role;
    private LocalDate joinedDate;
    private boolean active;
}