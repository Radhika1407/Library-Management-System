package com.lms.library_management.dto;

import lombok.Data;

@Data
public class OverdueDTO {

    private String username;
    private String bookTitle;
    private String dueDate;
    private long daysLate;
    private double fine;
}
