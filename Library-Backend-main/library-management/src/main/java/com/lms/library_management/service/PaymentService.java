package com.lms.library_management.service;

import com.lms.library_management.entity.Payment;

import java.util.List;

public interface PaymentService {

    // Record a locally collected cash payment for a borrow record.
    Payment payFine(Long borrowId, String paymentMethod, String username);

    // Get all payments by username
    List<Payment> getPaymentsByUsername(String username);

    // Get all payments (Admin)
    List<Payment> getAllPayments();

    // Get payment by borrowId
    Payment getPaymentByBorrowId(Long borrowId, String username);
}
