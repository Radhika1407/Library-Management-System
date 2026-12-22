package com.lms.library_management.dto;


import lombok.Data;

@Data
public class TopBookDTO {

    private String title;
    private long totalBorrows;
    private int rank;
}
