package com.lms.library_management.service;

import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Payment;

import java.util.List;

public interface PaymentService {

    // Record a locally collected cash payment for a borrow record.
    Payment recordFinePayment(Long borrowId, String paymentMethod, String recordedBy);

    // Get all payments by username
    List<Payment> getPaymentsByUsername(String username);

    // Get all payments (Admin)
    List<Payment> getAllPayments();

    List<Borrow> getPendingReturnedFines();

    // Get payment by borrowId
    Payment getPaymentByBorrowId(Long borrowId, String username);
}
