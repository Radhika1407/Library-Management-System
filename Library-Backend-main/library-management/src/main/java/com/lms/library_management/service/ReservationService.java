package com.lms.library_management.service;

import com.lms.library_management.entity.Reservation;

import java.util.List;

public interface ReservationService {

    // User reserves a book
    Reservation reserveBook(String username, Long bookId);

    // User cancels their reservation
    Reservation cancelReservation(Long reservationId, String username);

    // Get queue for a specific book
    List<Reservation> getQueueForBook(Long bookId);

    // Get all reservations by user
    List<Reservation> getUserReservations(String username);

    // Called automatically when book is returned
    // Assigns book to next person in queue
    void processQueue(Long bookId);
}