package com.lms.library_management.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
@org.hibernate.annotations.Check(constraints = "amount >= 0")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Which borrow record this payment is for
    @OneToOne
    @JoinColumn(name = "borrow_id")
    private Borrow borrow;

    // Who paid
    private String username;

    // How much was paid
    private double amount;

    // CASH is recorded locally; online or gateway verification is not implemented.
    private String paymentMethod;

    // RECORDED means the cash payment was recorded by the library system.
    private String paymentStatus;

    // When payment was made
    private LocalDate paymentDate;
}
