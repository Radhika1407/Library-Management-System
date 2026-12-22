package com.lms.library_management.repository;

import com.lms.library_management.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Get all payments by username
    List<Payment> findByUsername(String username);

    // Get payment by borrowId
    Optional<Payment> findByBorrowId(Long borrowId);

    // Get all successful payments
    List<Payment> findByPaymentStatus(String status);
}