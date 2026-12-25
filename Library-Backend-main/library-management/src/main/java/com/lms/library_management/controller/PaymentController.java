package com.lms.library_management.controller;

import com.lms.library_management.entity.Payment;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.service.PaymentService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

import java.util.List;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Admin manually records cash or externally verified online payment.
    @PostMapping("/pay-fine/{borrowId}")
    public Payment payFine(
            @PathVariable Long borrowId,
            @RequestParam String paymentMethod, Principal principal) {
        return paymentService.recordFinePayment(borrowId, paymentMethod, principal.getName());
    }

    // User sees their payment history
    @GetMapping("/user/{username}")
    public List<Payment> getUserPayments(@PathVariable String username, Principal principal) {
        return paymentService.getPaymentsByUsername(principal.getName());
    }

    // Admin sees all payments
    @GetMapping("/admin/all")
    public List<Payment> getAllPayments(@RequestParam(required = false) String username) {
        if (username == null || username.isBlank()) return paymentService.getAllPayments();
        return paymentService.getPaymentsByUsername(username.trim());
    }

    @GetMapping("/admin/pending-fines")
    public List<Borrow> getPendingReturnedFines() {
        return paymentService.getPendingReturnedFines();
    }

    // Get payment details for a specific borrow
    @GetMapping("/borrow/{borrowId}")
    public Payment getPaymentByBorrow(@PathVariable Long borrowId, Principal principal) {
        return paymentService.getPaymentByBorrowId(borrowId, principal.getName());
    }
}
