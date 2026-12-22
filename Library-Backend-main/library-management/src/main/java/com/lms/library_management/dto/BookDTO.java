package com.lms.library_management.dto;

import lombok.Data;

@Data
public class BookDTO {

    private String title;

    private String author;

    private String isbn;

    private int totalCopies;

    private int availableCopies;

    private Long genreId;
}
