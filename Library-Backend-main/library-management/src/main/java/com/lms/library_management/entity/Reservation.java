package com.lms.library_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Who reserved
    private String username;

    // Which book
    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    // Position in queue (1 = first, 2 = second...)
    private int queuePosition;

    // PENDING / FULFILLED / CANCELLED
    private String status;

    // When reservation was made
    private LocalDate reservedDate;

    // When reservation was fulfilled
    private LocalDate fulfilledDate;
}