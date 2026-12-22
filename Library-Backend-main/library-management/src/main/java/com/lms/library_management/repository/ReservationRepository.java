package com.lms.library_management.repository;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") Long id);

    // Check if user already reserved this book
    boolean existsByUsernameAndBookAndStatus(String username, Book book, String status);

    // Get all pending reservations for a book ordered by queue position
    List<Reservation> findByBookAndStatusOrderByQueuePositionAsc(Book book, String status);

    List<Reservation> findByBookAndStatusOrderByQueuePositionAscIdAsc(Book book, String status);

    // Get all reservations by username
    List<Reservation> findByUsername(String username);

    // Count pending reservations for a book (to calculate next queue position)
    long countByBookAndStatus(Book book, String status);

    // Get first in queue for a book
    Optional<Reservation> findFirstByBookAndStatusOrderByQueuePositionAsc(Book book, String status);
}
