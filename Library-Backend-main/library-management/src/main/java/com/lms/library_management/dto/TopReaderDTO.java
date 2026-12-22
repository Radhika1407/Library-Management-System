package com.lms.library_management.dto;

import lombok.Data;

@Data
public class TopReaderDTO {

        private String username;
        private long totalBooks;
        private String badge;
        private int rank;
    }
