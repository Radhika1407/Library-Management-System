package com.lms.library_management.dto;

import lombok.Data;

@Data
public class BorrowResponseDTO {

    private String bookTitle;
    private String username;
    private String borrowDate;
    private String dueDate;
    private boolean returned;
    private double fineAmount;
    private String fineStatus;
}
