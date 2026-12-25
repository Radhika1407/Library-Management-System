package com.lms.library_management.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_book_isbn", columnNames = "isbn"))
@org.hibernate.annotations.Check(constraints = "total_copies >= 0 AND available_copies >= 0 AND available_copies <= total_copies")

public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private String author;

    @Column(name = "isbn")
    private String isbn;

    private int totalCopies;

    private int availableCopies;

    @Column(nullable = false)
    private boolean active=true;

    @ManyToOne
    @JoinColumn(name="genre_id")
    private Genre genre;
}
