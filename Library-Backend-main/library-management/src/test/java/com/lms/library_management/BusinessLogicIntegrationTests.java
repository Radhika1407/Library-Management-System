package com.lms.library_management;

import com.lms.library_management.dto.BorrowDTO;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Genre;
import com.lms.library_management.entity.Payment;
import com.lms.library_management.entity.Reservation;
import com.lms.library_management.entity.Role;
import com.lms.library_management.entity.User;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.GenreRepository;
import com.lms.library_management.repository.PaymentRepository;
import com.lms.library_management.repository.ReservationRepository;
import com.lms.library_management.repository.ReviewRepository;
import com.lms.library_management.repository.UserRepository;
import com.lms.library_management.service.BorrowService;
import com.lms.library_management.service.PaymentService;
import com.lms.library_management.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BusinessLogicIntegrationTests {

    @Autowired private BorrowService borrowService;
    @Autowired private ReservationService reservationService;
    @Autowired private PaymentService paymentService;
    @Autowired private BookRepository bookRepository;
    @Autowired private BorrowRepository borrowRepository;
    @Autowired private GenreRepository genreRepository;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void clearDatabase() {
        paymentRepository.deleteAll();
        reviewRepository.deleteAll();
        reservationRepository.deleteAll();
        borrowRepository.deleteAll();
        bookRepository.deleteAll();
        genreRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void borrowingUsesFourteenDaysAndBlocksDuplicateOrUnavailableCopies() {
        saveUser("alice");
        saveUser("bob");
        Book book = saveBook("Borrow Rules", 1, 1);

        Borrow borrow = borrowService.borrowBook(borrowRequest(book, "alice"));

        assertEquals(LocalDate.now().plusDays(14), borrow.getDueDate());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertThrows(CustomException.class, () -> borrowService.borrowBook(borrowRequest(book, "alice")));
        assertThrows(CustomException.class, () -> borrowService.borrowBook(borrowRequest(book, "bob")));
        assertEquals(1, borrowRepository.findByUsername("alice").size());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void concurrentBorrowRequestsCannotOversubscribeOneCopy() throws Exception {
        saveUser("alice");
        saveUser("bob");
        Book book = saveBook("Concurrent Borrow", 1, 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> alice = executor.submit(() -> attemptBorrow(book, "alice", ready, start));
            Future<Boolean> bob = executor.submit(() -> attemptBorrow(book, "bob", ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int successfulBorrows = (alice.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (bob.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulBorrows);
            assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
            assertEquals(1, borrowRepository.findAll().stream()
                    .filter(borrow -> borrow.getBook().getId().equals(book.getId()) && !borrow.isReturned())
                    .count());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentBorrowsCannotExceedOneUsersActiveBorrowLimit() throws Exception {
        saveUser("alice");
        for (int index = 0; index < 2; index++) {
            Book existingBook = saveBook("Existing " + index, 1, 0);
            saveBorrow(existingBook, "alice", LocalDate.now().plusDays(5), 0);
        }
        Book firstAvailable = saveBook("Available A", 1, 1);
        Book secondAvailable = saveBook("Available B", 1, 1);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> attemptBorrow(firstAvailable, "alice", ready, start));
            Future<Boolean> second = executor.submit(() -> attemptBorrow(secondAvailable, "alice", ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int successfulBorrows = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulBorrows);
            assertEquals(3, borrowRepository.countByUsernameAndReturnedFalse("alice"));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void lateReturnAssessesFineOnceAndRestoresInventoryOnlyOnce() {
        Book book = saveBook("Return Rules", 2, 1);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(3), 0);

        assertThrows(CustomException.class, () -> borrowService.returnBook(borrow.getId(), "alice"));
        Borrow assessed = borrowRepository.findById(borrow.getId()).orElseThrow();
        assertEquals(15.0, assessed.getFineAmount());
        assertFalse(assessed.isReturned());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());

        assertThrows(CustomException.class, () -> borrowService.returnBook(borrow.getId(), "alice"));
        assertEquals(15.0, borrowRepository.findById(borrow.getId()).orElseThrow().getFineAmount());

        Payment payment = paymentService.payFine(borrow.getId(), "CASH", "alice");
        assertEquals("RECORDED", payment.getPaymentStatus());
        assertEquals("CASH", payment.getPaymentMethod());
        assertEquals(15.0, payment.getAmount());
        assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isFinePaid());
        assertThrows(CustomException.class, () -> paymentService.payFine(borrow.getId(), "CASH", "alice"));
        assertThrows(CustomException.class, () -> paymentService.payFine(borrow.getId(), "ONLINE", "alice"));
        assertEquals(1, paymentRepository.count());

        Borrow returned = borrowService.returnBook(borrow.getId(), "alice");
        assertTrue(returned.isReturned());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertThrows(CustomException.class, () -> borrowService.returnBook(borrow.getId(), "alice"));
        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void concurrentReturnRequestsRestoreOnlyOneCopy() throws Exception {
        Book book = saveBook("Concurrent Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().plusDays(5), 0);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> attemptReturn(borrow.getId(), ready, start));
            Future<Boolean> second = executor.submit(() -> attemptReturn(borrow.getId(), ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            int successfulReturns = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulReturns);
            assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isReturned());
            assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void reservationCancellationRenumbersQueueAndDuplicatePendingReservationsAreRejected() {
        Book book = saveBook("Reservation Queue", 1, 0);
        Reservation first = reservationService.reserveBook("alice", book.getId());
        Reservation second = reservationService.reserveBook("bob", book.getId());
        Reservation third = reservationService.reserveBook("carol", book.getId());

        assertEquals(1, first.getQueuePosition());
        assertEquals(2, second.getQueuePosition());
        assertEquals(3, third.getQueuePosition());
        assertThrows(CustomException.class, () -> reservationService.reserveBook("alice", book.getId()));

        reservationService.cancelReservation(second.getId(), "bob");
        assertEquals("CANCELLED", reservationRepository.findById(second.getId()).orElseThrow().getStatus());
        assertEquals(1, reservationRepository.findById(first.getId()).orElseThrow().getQueuePosition());
        assertEquals(2, reservationRepository.findById(third.getId()).orElseThrow().getQueuePosition());

        Reservation fourth = reservationService.reserveBook("dave", book.getId());
        assertEquals(3, fourth.getQueuePosition());
    }

    @Test
    void returningBookFulfillsNextReservationAndKeepsStockAndBorrowRecordsConsistent() {
        Book book = saveBook("Fulfillment", 1, 0);
        Borrow original = saveBorrow(book, "original", LocalDate.now().plusDays(5), 0);
        Reservation first = reservationService.reserveBook("alice", book.getId());
        Reservation second = reservationService.reserveBook("bob", book.getId());

        borrowService.returnBook(original.getId(), "original");

        assertTrue(borrowRepository.findById(original.getId()).orElseThrow().isReturned());
        Reservation fulfilled = reservationRepository.findById(first.getId()).orElseThrow();
        assertEquals("FULFILLED", fulfilled.getStatus());
        assertNotNull(fulfilled.getFulfilledDate());
        Borrow assignedBorrow = borrowRepository.findByUsername("alice").stream()
                .filter(borrow -> borrow.getBook().getId().equals(book.getId()) && !borrow.isReturned())
                .findFirst().orElseThrow();
        assertEquals(LocalDate.now().plusDays(14), assignedBorrow.getDueDate());
        assertEquals(1, reservationRepository.findById(second.getId()).orElseThrow().getQueuePosition());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void databaseConstraintRejectsNegativeAvailability() {
        Book book = saveBook("Inventory Constraint", 2, 1);
        book.setAvailableCopies(-1);

        assertThrows(DataIntegrityViolationException.class, () -> bookRepository.saveAndFlush(book));
    }

    private boolean attemptBorrow(Book book, String username, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            borrowService.borrowBook(borrowRequest(book, username));
            return true;
        } catch (CustomException exception) {
            return false;
        }
    }

    private boolean attemptReturn(Long borrowId, CountDownLatch ready, CountDownLatch start)
            throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            borrowService.returnBook(borrowId, "alice");
            return true;
        } catch (CustomException exception) {
            return false;
        }
    }

    private BorrowDTO borrowRequest(Book book, String username) {
        BorrowDTO dto = new BorrowDTO();
        dto.setBookId(book.getId());
        dto.setUserName(username);
        return dto;
    }

    private Book saveBook(String title, int totalCopies, int availableCopies) {
        Genre genre = new Genre();
        genre.setName("Test Genre");
        genre = genreRepository.save(genre);

        Book book = new Book();
        book.setTitle(title);
        book.setAuthor("Test Author");
        book.setIsbn("isbn-" + title.replace(' ', '-'));
        book.setGenre(genre);
        book.setTotalCopies(totalCopies);
        book.setAvailableCopies(availableCopies);
        return bookRepository.save(book);
    }

    private User saveUser(String username) {
        User user = new User();
        user.setName(username);
        user.setEmail(username + "@example.com");
        user.setUsername(username);
        user.setPassword("encoded-test-password");
        user.setRole(Role.USER);
        user.setJoinedDate(LocalDate.now());
        user.setActive(true);
        return userRepository.save(user);
    }

    private Borrow saveBorrow(Book book, String username, LocalDate dueDate, double fine) {
        Borrow borrow = new Borrow();
        borrow.setBook(book);
        borrow.setUsername(username);
        borrow.setBorrowDate(LocalDate.now().minusDays(2));
        borrow.setDueDate(dueDate);
        borrow.setFineAmount(fine);
        borrow.setReturned(false);
        borrow.setFinePaid(false);
        return borrowRepository.save(borrow);
    }
}
