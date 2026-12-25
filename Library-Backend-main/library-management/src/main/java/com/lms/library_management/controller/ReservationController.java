package com.lms.library_management.controller;

import com.lms.library_management.entity.Reservation;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.service.ReservationService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

import java.util.List;

@RestController
@RequestMapping("/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    // User reserves a book
    @PostMapping("/reserve")
    public Reservation reserveBook(
            @RequestParam String username,
            @RequestParam Long bookId, Principal principal) {
        return reservationService.reserveBook(principal.getName(), bookId);
    }

    // User cancels reservation
    @PostMapping("/cancel/{reservationId}")
    public Reservation cancelReservation(
            @PathVariable Long reservationId,
            @RequestParam String username, Principal principal) {
        return reservationService.cancelReservation(reservationId, principal.getName());
    }

    // Admin cancels any pending reservation while the student endpoint keeps its ownership check.
    @PostMapping("/admin/cancel/{reservationId}")
    public Reservation adminCancelReservation(@PathVariable Long reservationId) {
        return reservationService.cancelReservationAsAdmin(reservationId);
    }

    // See queue for a book
    @GetMapping("/queue/{bookId}")
    public List<Reservation> getQueue(@PathVariable Long bookId) {
        return reservationService.getQueueForBook(bookId);
    }

    // Admin physically issues an available copy to the first pending reservation.
    @PostMapping("/issue/{reservationId}")
    public Borrow issueReservation(@PathVariable Long reservationId) {
        return reservationService.issueReservedBook(reservationId);
    }

    // User sees their reservations
    @GetMapping("/user/{username}")
    public List<Reservation> getUserReservations(@PathVariable String username, Principal principal) {
        return reservationService.getUserReservations(principal.getName());
    }
}
