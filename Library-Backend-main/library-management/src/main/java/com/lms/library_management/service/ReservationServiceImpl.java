package com.lms.library_management.service;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Reservation;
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

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  BookRepository bookRepository,
                                  BorrowRepository borrowRepository) {
        this.reservationRepository = reservationRepository;
        this.bookRepository = bookRepository;
        this.borrowRepository = borrowRepository;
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

        Reservation existing = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new CustomException("Reservation not found"));
        Book book = bookRepository.findByIdForUpdate(existing.getBook().getId())
                .orElseThrow(() -> new CustomException("Book not found"));
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new CustomException("Reservation not found"));

        // Step 2 - Check if it belongs to this user
        if (!reservation.getUsername().equals(username)) {
            throw new CustomException("You can only cancel your own reservation");
        }

        // Step 3 - Check if already cancelled or fulfilled
        if (!reservation.getStatus().equals("PENDING")) {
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
    @Transactional
    public void processQueue(Long bookId) {

        Book book = bookRepository.findByIdForUpdate(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));

        if (!book.isActive() || book.getAvailableCopies() <= 0) {
            return;
        }

        List<Reservation> queue = reservationRepository
                .findByBookAndStatusOrderByQueuePositionAscIdAsc(book, "PENDING");
        normalizeQueue(queue);
        if (queue.isEmpty()) {
            return;
        }

        while (!queue.isEmpty()
                && borrowRepository.existsByUsernameAndBookAndReturnedFalse(queue.get(0).getUsername(), book)) {
            Reservation staleReservation = queue.remove(0);
            staleReservation.setStatus("CANCELLED");
            reservationRepository.save(staleReservation);
            normalizeQueue(queue);
        }
        if (queue.isEmpty()) {
            return;
        }

        Reservation reservation = queue.get(0);

        Borrow borrow = new Borrow();
        borrow.setBook(book);
        borrow.setUsername(reservation.getUsername());
        borrow.setBorrowDate(LocalDate.now());
        borrow.setDueDate(LocalDate.now().plusDays(BorrowServiceImpl.BORROW_PERIOD_DAYS));
        borrow.setFineAmount(0);
        borrow.setReturned(false);
        borrow.setFinePaid(false);

        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);
        borrowRepository.save(borrow);

        reservation.setStatus("FULFILLED");
        reservation.setFulfilledDate(LocalDate.now());
        reservationRepository.save(reservation);
        normalizeQueue(queue.subList(1, queue.size()));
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
