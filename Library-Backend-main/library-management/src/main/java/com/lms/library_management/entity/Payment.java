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

    // CASH or manually verified external ONLINE payment method.
    private String paymentMethod;

    // RECORDED means the librarian has verified and entered the payment.
    private String paymentStatus;

    @Column(name = "recorded_by")
    private String recordedBy;

    // When payment was made
    private LocalDate paymentDate;
}
