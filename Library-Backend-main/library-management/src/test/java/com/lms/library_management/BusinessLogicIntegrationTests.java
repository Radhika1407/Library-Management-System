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
import com.lms.library_management.service.BookService;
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
    @Autowired private BookService bookService;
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
    void returnBeforeDueDateMarksReturnedWithoutFine() {
        Book book = saveBook("Early Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().plusDays(1), 0);

        Borrow returned = borrowService.returnBookAsAdmin(borrow.getId());

        assertTrue(returned.isReturned());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(0.0, returned.getFineAmount());
        assertFalse(returned.isFinePaid());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void returnOnDueDateDoesNotGenerateFine() {
        Book book = saveBook("Due Date Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now(), 0);

        Borrow returned = borrowService.returnBookAsAdmin(borrow.getId());

        assertTrue(returned.isReturned());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(0.0, returned.getFineAmount());
        assertFalse(returned.isFinePaid());
    }

    @Test
    void oneDayLateReturnAssessesFiveRupeesAndStillReturnsBook() {
        assertLateReturnAssessedFine(1, 5.0);
    }

    @Test
    void fiveDaysLateReturnAssessesTwentyFiveRupeesAndStillReturnsBook() {
        assertLateReturnAssessedFine(5, 25.0);
    }

    @Test
    void unpaidFineDoesNotBlockPhysicalReturnAndRemainsUnpaid() {
        Book book = saveBook("Unpaid Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(2), 0);

        Borrow returned = borrowService.returnBookAsAdmin(borrow.getId());

        assertTrue(returned.isReturned());
        assertEquals(10.0, returned.getFineAmount());
        assertFalse(returned.isFinePaid());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void duplicateReturnIsRejectedAndDoesNotRestoreInventoryTwice() {
        Book book = saveBook("Duplicate Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().plusDays(1), 0);

        borrowService.returnBookAsAdmin(borrow.getId());
        assertThrows(CustomException.class, () -> borrowService.returnBookAsAdmin(borrow.getId()));

        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isReturned());
    }

    @Test
    void successfulReturnRestoresExactlyOneAvailableCopy() {
        Book book = saveBook("Single Inventory Restoration", 4, 2);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().plusDays(1), 0);

        borrowService.returnBookAsAdmin(borrow.getId());

        assertEquals(3, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void adminCanPayAssessedFineAfterPhysicalReturn() {
        Book book = saveBook("Pay After Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(3), 0);
        assertThrows(CustomException.class, () -> paymentService.recordFinePayment(borrow.getId(), "CASH", "admin"));
        assertEquals(0, paymentRepository.count());
        borrowService.returnBookAsAdmin(borrow.getId());

        Payment payment = paymentService.recordFinePayment(borrow.getId(), "CASH", "admin");

        assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isFinePaid());
        assertEquals(15.0, payment.getAmount());
        assertEquals("RECORDED", payment.getPaymentStatus());
        assertEquals("CASH", payment.getPaymentMethod());
        assertEquals("admin", payment.getRecordedBy());
        assertEquals(15.0, payment.getAmount());
    }

    @Test
    void paymentUsesStoredAssessedFineInsteadOfPaymentDate() {
        Book book = saveBook("Stored Fine", 1, 1);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(5), 15.0);
        borrow.setReturned(true);
        borrow.setReturnDate(LocalDate.now().minusDays(2));
        borrowRepository.save(borrow);

        Payment paid = paymentService.recordFinePayment(borrow.getId(), "CASH", "admin");

        assertEquals(15.0, paid.getAmount());
        assertEquals(15.0, paymentRepository.findByBorrowId(borrow.getId()).orElseThrow().getAmount());
    }

    @Test
    void paymentServiceRequiresReturnAndUsesTheStoredFine() {
        Book book = saveBook("Cash Payment After Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(4), 0);

        assertThrows(CustomException.class, () -> paymentService.recordFinePayment(borrow.getId(), "CASH", "admin"));
        assertEquals(0, paymentRepository.count());

        borrowService.returnBookAsAdmin(borrow.getId());
        double assessedFine = borrowRepository.findById(borrow.getId()).orElseThrow().getFineAmount();
        Payment payment = paymentService.recordFinePayment(borrow.getId(), "CASH", "admin");

        assertEquals(assessedFine, payment.getAmount());
        assertEquals("RECORDED", payment.getPaymentStatus());
        assertEquals("CASH", payment.getPaymentMethod());
        assertEquals("admin", payment.getRecordedBy());
        assertEquals(assessedFine, borrowRepository.findById(borrow.getId()).orElseThrow().getFineAmount());
    }

    @Test
    void adminCanManuallyRecordExternallyVerifiedOnlinePayment() {
        Book book = saveBook("External Online Payment", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(2), 10.0);
        borrow.setReturned(true);
        borrow.setReturnDate(LocalDate.now());
        borrowRepository.save(borrow);

        Payment payment = paymentService.recordFinePayment(borrow.getId(), " online ", "admin");

        assertEquals("ONLINE", payment.getPaymentMethod());
        assertEquals("RECORDED", payment.getPaymentStatus());
        assertEquals(10.0, payment.getAmount());
        assertEquals("admin", payment.getRecordedBy());
        assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isFinePaid());
    }

    @Test
    void duplicateFinePaymentIsRejected() {
        Book book = saveBook("Duplicate Fine Payment", 1, 1);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(1), 5.0);
        borrow.setReturned(true);
        borrow.setReturnDate(LocalDate.now());
        borrowRepository.save(borrow);

        paymentService.recordFinePayment(borrow.getId(), "CASH", "admin");
        assertThrows(CustomException.class, () -> paymentService.recordFinePayment(borrow.getId(), "ONLINE", "admin"));

        assertEquals(1, paymentRepository.count());
    }

    @Test
    void unpaidReturnedFineStillBlocksAnotherBorrow() {
        saveUser("alice");
        Book returnedBook = saveBook("Fine Blocking Return", 1, 0);
        Borrow overdue = saveBorrow(returnedBook, "alice", LocalDate.now().minusDays(1), 0);
        borrowService.returnBookAsAdmin(overdue.getId());
        Book nextBook = saveBook("Next Borrow", 1, 1);

        assertFalse(borrowRepository.findById(overdue.getId()).orElseThrow().isFinePaid());
        assertThrows(CustomException.class, () -> borrowService.borrowBook(borrowRequest(nextBook, "alice")));
        assertEquals(1, nextBook.getAvailableCopies());

        paymentService.recordFinePayment(overdue.getId(), "CASH", "admin");
        Borrow afterPayment = borrowService.borrowBook(borrowRequest(nextBook, "alice"));
        assertEquals("alice", afterPayment.getUsername());
        assertEquals(0, bookRepository.findById(nextBook.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void paymentDoesNotChangeReturnDateOrAssessedFine() {
        Book book = saveBook("Payment Stability", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(4), 0);
        Borrow returned = borrowService.returnBookAsAdmin(borrow.getId());
        LocalDate assessedReturnDate = returned.getReturnDate();
        double assessedFine = returned.getFineAmount();

        paymentService.recordFinePayment(borrow.getId(), "CASH", "admin");

        Borrow afterPayment = borrowRepository.findById(borrow.getId()).orElseThrow();
        assertEquals(assessedReturnDate, afterPayment.getReturnDate());
        assertEquals(assessedFine, afterPayment.getFineAmount());
        assertTrue(afterPayment.isFinePaid());
    }

    @Test
    void pendingFineSummaryExcludesFineAlreadyPaid() {
        Borrow pending = saveBorrow(saveBook("Pending Fine Summary", 1, 1), "alice", LocalDate.now(), 10.0);
        Borrow paid = saveBorrow(saveBook("Paid Fine Summary", 1, 1), "alice", LocalDate.now(), 15.0);
        pending.setReturned(true);
        pending.setReturnDate(LocalDate.now());
        borrowRepository.save(pending);
        paid.setReturned(true);
        paid.setFinePaid(true);
        borrowRepository.save(paid);

        assertEquals(10.0, borrowService.getTotalFine("alice"));
        assertEquals(pending.getId(), paymentService.getPendingReturnedFines().stream()
                .map(Borrow::getId).findFirst().orElseThrow());
    }

    @Test
    void zeroFineDoesNotRequireOrRecordPayment() {
        Book book = saveBook("No Fine Return", 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now(), 0);
        borrowService.returnBookAsAdmin(borrow.getId());

        assertThrows(CustomException.class, () -> paymentService.recordFinePayment(borrow.getId(), "CASH", "admin"));
        assertEquals(0, paymentRepository.count());
        assertFalse(borrowRepository.findById(borrow.getId()).orElseThrow().isFinePaid());
    }

    @Test
    void softDeleteRejectsBookWithActiveBorrowAndPendingReservation() {
        Book borrowedBook = saveBook("Cannot Delete Active Borrow", 1, 0);
        saveBorrow(borrowedBook, "alice", LocalDate.now().plusDays(4), 0);
        assertThrows(CustomException.class, () -> bookService.deleteBook(borrowedBook.getId()));
        assertTrue(bookRepository.findById(borrowedBook.getId()).orElseThrow().isActive());

        Book reservedBook = saveBook("Cannot Delete Pending Reservation", 1, 0);
        reservationService.reserveBook("bob", reservedBook.getId());
        assertThrows(CustomException.class, () -> bookService.deleteBook(reservedBook.getId()));
        assertTrue(bookRepository.findById(reservedBook.getId()).orElseThrow().isActive());
    }

    @Test
    void softDeletePreservesHistoryAndHidesBookFromNormalOperations() {
        saveUser("alice");
        Book book = saveBook("Soft Deleted Book", 1, 1);
        Borrow history = saveBorrow(book, "alice", LocalDate.now().minusDays(2), 10.0);
        history.setReturned(true);
        history.setFinePaid(true);
        history.setReturnDate(LocalDate.now());
        borrowRepository.save(history);
        Payment oldPayment = new Payment();
        oldPayment.setBorrow(history);
        oldPayment.setUsername("alice");
        oldPayment.setAmount(10.0);
        oldPayment.setPaymentMethod("CASH");
        oldPayment.setPaymentStatus("RECORDED");
        oldPayment.setPaymentDate(LocalDate.now());
        oldPayment.setRecordedBy("admin");
        paymentRepository.save(oldPayment);

        bookService.deleteBook(book.getId());

        assertFalse(bookRepository.findById(book.getId()).orElseThrow().isActive());
        assertTrue(bookService.getAllBooks().stream().noneMatch(candidate -> candidate.getId().equals(book.getId())));
        assertThrows(CustomException.class, () -> bookService.getBookById(book.getId()));
        assertEquals(1, borrowRepository.findByUsername("alice").size());
        assertEquals(1, paymentRepository.findByUsername("alice").size());
        assertThrows(CustomException.class, () -> reservationService.reserveBook("alice", book.getId()));
        assertThrows(CustomException.class, () -> borrowService.borrowBook(borrowRequest(book, "alice")));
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
    void returningBookLeavesReservationsPendingAndDoesNotCreateAnotherBorrow() {
        saveUser("alice");
        saveUser("bob");
        saveUser("carol");
        Book book = saveBook("Fulfillment", 1, 0);
        Borrow original = saveBorrow(book, "original", LocalDate.now().plusDays(5), 0);
        Reservation first = reservationService.reserveBook("alice", book.getId());
        Reservation second = reservationService.reserveBook("bob", book.getId());

        borrowService.returnBook(original.getId(), "original");

        assertTrue(borrowRepository.findById(original.getId()).orElseThrow().isReturned());
        assertEquals("PENDING", reservationRepository.findById(first.getId()).orElseThrow().getStatus());
        assertEquals("PENDING", reservationRepository.findById(second.getId()).orElseThrow().getStatus());
        assertEquals(1, reservationRepository.findById(first.getId()).orElseThrow().getQueuePosition());
        assertEquals(2, reservationRepository.findById(second.getId()).orElseThrow().getQueuePosition());
        assertTrue(borrowRepository.findByUsername("alice").isEmpty());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertThrows(CustomException.class, () -> borrowService.borrowBook(borrowRequest(book, "carol")));
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.findByUsername("carol").isEmpty());
    }

    @Test
    void adminIssuedReservationUsesNormalBorrowRulesAndFulfilsOnlyAfterSuccess() {
        saveUser("alice");
        saveUser("bob");
        Book book = saveBook("Admin Reservation Issue", 1, 0);
        Borrow original = saveBorrow(book, "original", LocalDate.now().plusDays(5), 0);
        Reservation first = reservationService.reserveBook("alice", book.getId());
        Reservation second = reservationService.reserveBook("bob", book.getId());

        borrowService.returnBook(original.getId(), "original");
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertEquals("PENDING", reservationRepository.findById(first.getId()).orElseThrow().getStatus());

        Borrow issued = reservationService.issueReservedBook(first.getId());

        assertEquals("alice", issued.getUsername());
        assertEquals(LocalDate.now().plusDays(14), issued.getDueDate());
        Reservation fulfilled = reservationRepository.findById(first.getId()).orElseThrow();
        assertEquals("FULFILLED", fulfilled.getStatus());
        assertNotNull(fulfilled.getFulfilledDate());
        assertEquals(1, reservationRepository.findById(second.getId()).orElseThrow().getQueuePosition());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void failedReservationIssueLeavesReservationAndInventoryUnchanged() {
        User alice = saveUser("alice");
        Book book = saveBook("Failed Reservation Issue", 1, 0);
        Borrow original = saveBorrow(book, "original", LocalDate.now().plusDays(5), 0);
        Reservation pending = reservationService.reserveBook("alice", book.getId());

        borrowService.returnBook(original.getId(), "original");
        alice.setActive(false);
        userRepository.save(alice);

        assertThrows(CustomException.class, () -> reservationService.issueReservedBook(pending.getId()));

        assertEquals("PENDING", reservationRepository.findById(pending.getId()).orElseThrow().getStatus());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.findByUsername("alice").isEmpty());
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

    private void assertLateReturnAssessedFine(int daysLate, double expectedFine) {
        Book book = saveBook("Late Return " + daysLate + " Days", 2, 1);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().minusDays(daysLate), 0);

        Borrow returned = borrowService.returnBookAsAdmin(borrow.getId());

        assertTrue(returned.isReturned());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(expectedFine, returned.getFineAmount());
        assertFalse(returned.isFinePaid());
        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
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
