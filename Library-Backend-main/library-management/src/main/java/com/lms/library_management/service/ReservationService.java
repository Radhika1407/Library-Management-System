package com.lms.library_management.service;

import com.lms.library_management.entity.Reservation;
import com.lms.library_management.entity.Borrow;

import java.util.List;

public interface ReservationService {

    // User reserves a book
    Reservation reserveBook(String username, Long bookId);

    // User cancels their reservation
    Reservation cancelReservation(Long reservationId, String username);

    // Admin cancels any pending reservation.
    Reservation cancelReservationAsAdmin(Long reservationId);

    // Get queue for a specific book
    List<Reservation> getQueueForBook(Long bookId);

    // Get all reservations by user
    List<Reservation> getUserReservations(String username);

    // Admin physically issues an available copy to the next pending reservation.
    Borrow issueReservedBook(Long reservationId);
}
