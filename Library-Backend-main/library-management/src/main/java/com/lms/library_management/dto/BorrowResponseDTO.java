package com.lms.library_management.dto;

import lombok.Data;

@Data
public class BorrowResponseDTO {

    private Long id;
    private String bookTitle;
    private String username;
    private String borrowDate;
    private String dueDate;
    private String returnDate;
    private boolean returned;
    private double fineAmount;
    private String fineStatus;
}
