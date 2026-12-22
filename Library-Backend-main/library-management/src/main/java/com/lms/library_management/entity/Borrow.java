package com.lms.library_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Entity
@Data
@org.hibernate.annotations.Check(constraints = "fine_amount >= 0")
public class Borrow {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name="book_id")
    private Book book;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private LocalDate borrowDate;

    private LocalDate returnDate;

    @Column(nullable = false)
    private boolean returned=false;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Column(nullable = false)
    private double fineAmount;

    @Column(columnDefinition = "TINYINT(1)")
    private boolean finePaid;

    public String getFineStatus() {
        if (fineAmount <= 0) return "NOT_APPLICABLE";
        if (finePaid) return "PAID";
        return "PENDING";
    }




}
