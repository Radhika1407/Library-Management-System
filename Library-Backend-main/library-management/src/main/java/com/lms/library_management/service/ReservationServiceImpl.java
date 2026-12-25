package com.lms.library_management.service;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Reservation;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final BookRepository bookRepository;
    private final BorrowRepository borrowRepository;
    private final BorrowService borrowService;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  BookRepository bookRepository,
                                  BorrowRepository borrowRepository,
                                  BorrowService borrowService) {
        this.reservationRepository = reservationRepository;
        this.bookRepository = bookRepository;
        this.borrowRepository = borrowRepository;
        this.borrowService = borrowService;
    }

    @Override
    @Transactional
    public Reservation reserveBook(String username, Long bookId) {

        // The book lock serializes inventory changes and active reservations for this title.
        Book book = bookRepository.findByIdForUpdate(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));

        // Step 2 - Check book is active
        if (!book.isActive()) {
            throw new CustomException("This book is not available for reservation");
        }

        // Step 3 - If book has copies available, no need to reserve
        if (book.getAvailableCopies() > 0) {
            throw new CustomException("Book is available, please borrow directly");
        }

        if (borrowRepository.existsByUsernameAndBookAndReturnedFalse(username, book)) {
            throw new CustomException("You already have an active borrow for this book");
        }

        boolean alreadyReserved = reservationRepository
                .existsByUsernameAndBookAndStatus(username, book, "PENDING");
        if (alreadyReserved) {
            throw new CustomException("You already have a pending reservation for this book");
        }

        List<Reservation> queue = reservationRepository
                .findByBookAndStatusOrderByQueuePositionAscIdAsc(book, "PENDING");
        normalizeQueue(queue);
        int queuePosition = queue.size() + 1;

        // Step 6 - Create reservation
        Reservation reservation = new Reservation();
        reservation.setUsername(username);
        reservation.setBook(book);
        reservation.setQueuePosition(queuePosition);
        reservation.setStatus("PENDING");
        reservation.setReservedDate(LocalDate.now());

        return reservationRepository.save(reservation);
    }

    @Override
    @Transactional
    public Reservation cancelReservation(Long reservationId, String username) {
        return cancelReservationInternal(reservationId, username);
    }

    @Override
    @Transactional
    public Reservation cancelReservationAsAdmin(Long reservationId) {
        return cancelReservationInternal(reservationId, null);
    }

    private Reservation cancelReservationInternal(Long reservationId, String username) {
        Reservation existing = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new CustomException("Reservation not found"));
        Book book = bookRepository.findByIdForUpdate(existing.getBook().getId())
                .orElseThrow(() -> new CustomException("Book not found"));
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new CustomException("Reservation not found"));

        // Step 2 - Check if it belongs to this user
        if (username != null && !reservation.getUsername().equals(username)) {
            throw new CustomException("You can only cancel your own reservation");
        }

        // Both admin and student cancellation are only valid from PENDING.
        if (!"PENDING".equals(reservation.getStatus())) {
            throw new CustomException("Only pending reservations can be cancelled");
        }

        // Step 4 - Cancel it
        reservation.setStatus("CANCELLED");
        Reservation cancelled = reservationRepository.save(reservation);
        normalizeQueue(reservationRepository
                .findByBookAndStatusOrderByQueuePositionAscIdAsc(book, "PENDING"));
        return cancelled;
    }

    @Override
    public List<Reservation> getQueueForBook(Long bookId) {

        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));

        return reservationRepository
                .findByBookAndStatusOrderByQueuePositionAsc(book, "PENDING");
    }

    @Override
    public List<Reservation> getUserReservations(String username) {
        return reservationRepository.findByUsername(username);
    }

    @Override
    public Borrow issueReservedBook(Long reservationId) {
        return borrowService.borrowReservedBook(reservationId);
    }

    private void normalizeQueue(List<Reservation> queue) {
        for (int index = 0; index < queue.size(); index++) {
            Reservation reservation = queue.get(index);
            int correctPosition = index + 1;
            if (reservation.getQueuePosition() != correctPosition) {
                reservation.setQueuePosition(correctPosition);
                reservationRepository.save(reservation);
            }
        }
    }
}
