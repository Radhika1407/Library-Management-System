package com.lms.library_management.service;

import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Payment;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final BorrowRepository borrowRepository;

    public PaymentServiceImpl(PaymentRepository paymentRepository,
                              BorrowRepository borrowRepository) {
        this.paymentRepository = paymentRepository;
        this.borrowRepository = borrowRepository;
    }

    @Override
    @Transactional
    public Payment payFine(Long borrowId, String paymentMethod, String username) {

        // Step 1 - Find the borrow record
        Borrow borrow = borrowRepository.findByIdForUpdate(borrowId)
                .orElseThrow(() -> new CustomException("Borrow record not found"));

        if (!borrow.getUsername().equals(username)) {
            throw new CustomException("You can only pay fines for your own borrow records");
        }

        if (!"CASH".equalsIgnoreCase(paymentMethod == null ? "" : paymentMethod.trim())) {
            throw new CustomException("Only locally recorded cash payments are supported");
        }

        // Step 2 - Check if fine exists
        if (borrow.getFineAmount() <= 0) {
            throw new CustomException("No fine to pay for this borrow");
        }

        // Step 3 - Check if already paid
        if (borrow.isFinePaid()) {
            throw new CustomException("Fine already paid for this borrow");
        }

        if (borrow.getDueDate() != null && borrow.getDueDate().isBefore(LocalDate.now())) {
            long daysLate = java.time.temporal.ChronoUnit.DAYS
                    .between(borrow.getDueDate(), LocalDate.now());
            borrow.setFineAmount(daysLate * BorrowServiceImpl.FINE_PER_DAY);
        }

        // Step 4 - Check if payment already exists
        paymentRepository.findByBorrowId(borrowId).ifPresent(p -> {
            throw new CustomException("Payment already recorded for this borrow");
        });

        // Step 5 - Mark borrow as fine paid
        borrow.setFinePaid(true);
        borrowRepository.save(borrow);

        // Step 6 - Create payment record
        Payment payment = new Payment();
        payment.setBorrow(borrow);
        payment.setUsername(borrow.getUsername());
        payment.setAmount(borrow.getFineAmount());
        payment.setPaymentMethod("CASH");
        payment.setPaymentStatus("RECORDED");
        payment.setPaymentDate(LocalDate.now());

        return paymentRepository.save(payment);
    }

    @Override
    public List<Payment> getPaymentsByUsername(String username) {
        return paymentRepository.findByUsername(username);
    }

    @Override
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @Override
    public Payment getPaymentByBorrowId(Long borrowId, String username) {
        Payment payment = paymentRepository.findByBorrowId(borrowId)
                .orElseThrow(() -> new CustomException("No payment found for this borrow"));
        if (!payment.getUsername().equals(username)) {
            throw new CustomException("You can only view your own payments");
        }
        return payment;
    }
}
