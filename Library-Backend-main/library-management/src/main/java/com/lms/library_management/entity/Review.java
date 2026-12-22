package com.lms.library_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Who wrote the review
    private String username;

    // Which book
    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    // Rating 1-5
    private int rating;

    // Review comment
    private String comment;

    // When review was written
    private LocalDate reviewDate;
}