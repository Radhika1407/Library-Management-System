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
import java.util.Locale;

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
    public Payment recordFinePayment(Long borrowId, String paymentMethod, String recordedBy) {

        // Step 1 - Find the borrow record
        Borrow borrow = borrowRepository.findByIdForUpdate(borrowId)
                .orElseThrow(() -> new CustomException("Borrow record not found"));

        String normalizedMethod = paymentMethod == null ? "" : paymentMethod.trim().toUpperCase(Locale.ROOT);
        if (!"CASH".equals(normalizedMethod) && !"ONLINE".equals(normalizedMethod)) {
            throw new CustomException("Payment method must be CASH or ONLINE");
        }
        if (recordedBy == null || recordedBy.isBlank()) {
            throw new CustomException("Admin identity is required to record payment");
        }

        if (!borrow.isReturned()) {
            throw new CustomException("The book must be physically returned before paying its fine");
        }

        // Step 2 - Check if fine exists
        if (borrow.getFineAmount() <= 0) {
            throw new CustomException("No fine to pay for this borrow");
        }

        // Step 3 - Check if already paid
        if (borrow.isFinePaid()) {
            throw new CustomException("Fine already paid for this borrow");
        }

        // Step 4 - Check if payment already exists
        paymentRepository.findByBorrowId(borrowId).ifPresent(p -> {
            throw new CustomException("Payment already recorded for this borrow");
        });

        // The assessed fine is authoritative; callers cannot supply a different amount.
        Payment payment = new Payment();
        payment.setBorrow(borrow);
        payment.setUsername(borrow.getUsername());
        payment.setAmount(borrow.getFineAmount());
        payment.setPaymentMethod(normalizedMethod);
        payment.setPaymentStatus("RECORDED");
        payment.setPaymentDate(LocalDate.now());
        payment.setRecordedBy(recordedBy);

        borrow.setFinePaid(true);
        borrowRepository.save(borrow);
        return paymentRepository.saveAndFlush(payment);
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
    public List<Borrow> getPendingReturnedFines() {
        return borrowRepository.findByReturnedTrueAndFinePaidFalseAndFineAmountGreaterThanOrderByReturnDateAscIdAsc(0);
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
