package com.lms.library_management;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.entity.Genre;
import com.lms.library_management.entity.Payment;
import com.lms.library_management.entity.Reservation;
import com.lms.library_management.entity.Review;
import com.lms.library_management.entity.Role;
import com.lms.library_management.entity.User;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.GenreRepository;
import com.lms.library_management.repository.PaymentRepository;
import com.lms.library_management.repository.ReservationRepository;
import com.lms.library_management.repository.ReviewRepository;
import com.lms.library_management.repository.UserRepository;
import com.lms.library_management.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.cors.allowed-origins=https://portfolio.example")
@AutoConfigureMockMvc
class SecurityIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private GenreRepository genreRepository;
    @Autowired private BookRepository bookRepository;
    @Autowired private BorrowRepository borrowRepository;
    @Autowired private ReservationRepository reservationRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ReviewRepository reviewRepository;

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
    void healthCheckIsPublicAndConfiguredCorsOriginIsAllowed() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .options("/actuator/health")
                        .header("Origin", "https://portfolio.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Access-Control-Allow-Origin", "https://portfolio.example"));
    }

    @Test
    void publicRegistrationAlwaysCreatesUserEvenWhenAdminRoleIsSubmitted() throws Exception {
        String request = """
                {"name":"Alice Example","email":"alice@example.com","username":"alice",
                 "password":"Password!1","phone":"1234567890","role":"ADMIN"}
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));

        org.junit.jupiter.api.Assertions.assertEquals(Role.USER,
                userRepository.findByUsername("alice").orElseThrow().getRole());
    }

    @Test
    void userScopedReadsAndBorrowCreationUseJwtIdentity() throws Exception {
        saveUser("alice", "alice@example.com", Role.USER);
        saveUser("bob", "bob@example.com", Role.USER);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Example Book", genre, 2, 2);
        Borrow aliceBorrow = saveBorrow(book, "alice", LocalDate.now().plusDays(5), 0);
        Borrow bobBorrow = saveBorrow(book, "bob", LocalDate.now().plusDays(5), 0);
        Reservation aliceReservation = saveReservation(book, "alice");
        saveReservation(book, "bob");
        saveReview(book, "alice");
        saveReview(book, "bob");
        savePayment(aliceBorrow, "alice");
        savePayment(bobBorrow, "bob");

        String aliceToken = token("alice", "USER");
        mockMvc.perform(get("/users/profile/bob").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));
        mockMvc.perform(get("/borrow/user/bob").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("alice"));
        mockMvc.perform(get("/reservations/user/bob").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("alice"));
        mockMvc.perform(get("/payments/user/bob").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("alice"));
        mockMvc.perform(get("/reviews/user/bob").header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("alice"));

        mockMvc.perform(get("/payments/borrow/" + bobBorrow.getId())
                        .header("Authorization", bearer(aliceToken)))
                .andExpect(status().isBadRequest());

        Book outOfStockBook = saveBook("Reserved Book", genre, 1, 0);
        mockMvc.perform(post("/reservations/reserve")
                        .param("username", "bob")
                        .param("bookId", outOfStockBook.getId().toString())
                        .header("Authorization", bearer(aliceToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        Book borrowTestBook = saveBook("Borrow Identity Book", genre, 1, 1);
        mockMvc.perform(post("/borrow")
                        .header("Authorization", bearer(aliceToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + borrowTestBook.getId() + ",\"userName\":\"bob\"}"))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertEquals("alice", aliceReservation.getUsername());
        org.junit.jupiter.api.Assertions.assertEquals(2, userRepository.count());
        org.junit.jupiter.api.Assertions.assertEquals(1,
                bookRepository.findById(borrowTestBook.getId()).orElseThrow().getAvailableCopies());
        org.junit.jupiter.api.Assertions.assertFalse(borrowRepository.existsByUsernameAndBookAndReturnedFalse(
                "alice", borrowTestBook));
        org.junit.jupiter.api.Assertions.assertTrue(reservationRepository.findAll().stream()
                .anyMatch(reservation -> reservation.getBook().getId().equals(outOfStockBook.getId())
                        && reservation.getUsername().equals("alice")));
    }

    @Test
    void userBorrowHistoryIsPrincipalScopedAndIncludesReturnedLoans() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book activeBook = saveBook("Active History Book", genre, 1, 0);
        Book returnedBook = saveBook("Returned History Book", genre, 1, 1);
        Book otherUserBook = saveBook("Other User History Book", genre, 1, 0);
        Borrow active = saveBorrow(activeBook, "alice", LocalDate.now().plusDays(5), 0);
        Borrow returned = saveBorrow(returnedBook, "alice", LocalDate.now().minusDays(3), 10);
        returned.setReturned(true);
        returned.setReturnDate(LocalDate.now().minusDays(1));
        borrowRepository.save(returned);
        saveBorrow(otherUserBook, "bob", LocalDate.now().plusDays(4), 0);

        mockMvc.perform(get("/borrow/history")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.id == " + active.getId() + ")].returned").value(false))
                .andExpect(jsonPath("$[?(@.id == " + returned.getId() + ")].returned").value(true))
                .andExpect(jsonPath("$[?(@.id == " + returned.getId() + ")].returnDate")
                        .value(LocalDate.now().minusDays(1).toString()));

        mockMvc.perform(get("/borrow/history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminActiveBorrowingsExposeReturnableIdsAndHistoryIncludesReturnDate() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book activeBook = saveBook("Admin Active History", genre, 1, 0);
        Book returnedBook = saveBook("Admin Returned History", genre, 1, 1);
        Borrow active = saveBorrow(activeBook, "alice", LocalDate.now().plusDays(5), 0);
        Borrow returned = saveBorrow(returnedBook, "alice", LocalDate.now().minusDays(3), 5);
        returned.setReturned(true);
        returned.setReturnDate(LocalDate.now().minusDays(1));
        borrowRepository.save(returned);

        mockMvc.perform(get("/admin/borrow/active")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/borrow/active")
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(active.getId()))
                .andExpect(jsonPath("$[0].username").value("alice"));

        mockMvc.perform(get("/admin/borrow/history").param("username", "alice")
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.id == " + returned.getId() + ")].returnDate")
                        .value(LocalDate.now().minusDays(1).toString()));
    }

    @Test
    void userCannotIssueBookAndAdminCanIssueToSelectedActiveUser() throws Exception {
        saveUser("alice", "alice@example.com", Role.USER);
        saveUser("admin", "admin@example.com", Role.ADMIN);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Admin Issue", genre, 1, 1);
        String request = "{\"bookId\":" + book.getId() + ",\"userName\":\"alice\"}";

        mockMvc.perform(post("/borrow")
                        .header("Authorization", bearer(token("alice", "USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isForbidden());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertEquals(0, borrowRepository.count());

        mockMvc.perform(post("/borrow")
                        .header("Authorization", bearer(token("admin", "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.dueDate").value(LocalDate.now().plusDays(14).toString()));

        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.existsByUsernameAndBookAndReturnedFalse("alice", book));
    }

    @Test
    void adminCannotIssueBookToInactiveUserOrAdminAccount() throws Exception {
        saveUser("admin", "admin@example.com", Role.ADMIN);
        saveUser("inactive", "inactive@example.com", Role.USER, false);
        saveUser("second-admin", "second-admin@example.com", Role.ADMIN);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Invalid Issue Target", genre, 2, 2);
        String adminAuthorization = bearer(token("admin", "ADMIN"));

        mockMvc.perform(post("/borrow").header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + book.getId() + ",\"userName\":\"inactive\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/borrow").header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + book.getId() + ",\"userName\":\"second-admin\"}"))
                .andExpect(status().isBadRequest());

        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertEquals(0, borrowRepository.count());
    }

    @Test
    void userCannotReturnButAdminCanReturnAnotherUsersBorrowOnlyOnce() throws Exception {
        saveUser("alice", "alice@example.com", Role.USER);
        saveUser("admin", "admin@example.com", Role.ADMIN);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Admin Return", genre, 1, 0);
        Borrow borrow = saveBorrow(book, "alice", LocalDate.now().plusDays(5), 0);
        String returnPath = "/borrow/return/" + borrow.getId();

        mockMvc.perform(post(returnPath).header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertFalse(borrowRepository.findById(borrow.getId()).orElseThrow().isReturned());

        mockMvc.perform(post(returnPath).header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.returned").value(true));
        mockMvc.perform(post(returnPath).header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isBadRequest());

        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.findById(borrow.getId()).orElseThrow().isReturned());
    }

    @Test
    void reservationIssueIsAdminOnlyAndKeepsReservationPendingUntilSuccessfulIssue() throws Exception {
        saveUser("alice", "alice@example.com", Role.USER);
        saveUser("admin", "admin@example.com", Role.ADMIN);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Reserved Admin Issue", genre, 1, 0);
        Borrow original = saveBorrow(book, "original", LocalDate.now().plusDays(5), 0);
        Reservation pending = saveReservation(book, "alice");

        mockMvc.perform(post("/reservations/issue/" + pending.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/borrow/return/" + original.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());
        assertEquals("PENDING", reservationRepository.findById(pending.getId()).orElseThrow().getStatus());
        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());

        mockMvc.perform(post("/reservations/issue/" + pending.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        assertEquals("FULFILLED", reservationRepository.findById(pending.getId()).orElseThrow().getStatus());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(borrowRepository.existsByUsernameAndBookAndReturnedFalse("alice", book));
    }

    @Test
    void adminCanCancelAnyUsersPendingReservation() throws Exception {
        saveUser("admin", "admin@example.com", Role.ADMIN);
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Admin Cancellation", genre, 2, 0);
        Reservation reservation = saveReservation(book, "alice");

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservation.getId()))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals("CANCELLED", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void normalUserCannotAccessAdminReservationCancellation() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Protected Cancellation", genre, 1, 0);
        Reservation reservation = saveReservation(book, "bob");

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());

        assertEquals("PENDING", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCannotCancelFulfilledReservation() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Fulfilled Reservation", genre, 1, 0);
        Reservation reservation = saveReservation(book, "alice");
        reservation.setStatus("FULFILLED");
        reservationRepository.save(reservation);

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isBadRequest());

        assertEquals("FULFILLED", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCannotCancelAlreadyCancelledReservation() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Cancelled Reservation", genre, 1, 0);
        Reservation reservation = saveReservation(book, "alice");
        reservation.setStatus("CANCELLED");
        reservationRepository.save(reservation);

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isBadRequest());

        assertEquals("CANCELLED", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminCancellationReturnsBadRequestForUnknownReservationId() throws Exception {
        mockMvc.perform(post("/reservations/admin/cancel/987654")
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminReservationCancellationDoesNotChangeInventory() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Cancellation Has No Inventory Effect", genre, 3, 0);
        Reservation reservation = saveReservation(book, "alice");

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());

        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void adminReservationCancellationDoesNotCreateBorrowingRecord() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Cancellation Creates No Borrow", genre, 1, 0);
        Reservation reservation = saveReservation(book, "alice");
        long borrowCountBefore = borrowRepository.count();

        mockMvc.perform(post("/reservations/admin/cancel/" + reservation.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());

        assertEquals(borrowCountBefore, borrowRepository.count());
    }

    @Test
    void adminCancellationPreservesFifoOrderAndRenumbersRemainingPendingQueue() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Queue Cancellation", genre, 3, 0);
        Reservation first = saveReservation(book, "first");
        Reservation cancelled = saveReservation(book, "second");
        Reservation third = saveReservation(book, "third");

        mockMvc.perform(post("/reservations/admin/cancel/" + cancelled.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());

        Reservation persistedFirst = reservationRepository.findById(first.getId()).orElseThrow();
        Reservation persistedCancelled = reservationRepository.findById(cancelled.getId()).orElseThrow();
        Reservation persistedThird = reservationRepository.findById(third.getId()).orElseThrow();
        assertEquals(1, persistedFirst.getQueuePosition());
        assertEquals("CANCELLED", persistedCancelled.getStatus());
        assertEquals(2, persistedCancelled.getQueuePosition());
        assertEquals(2, persistedThird.getQueuePosition());
        assertEquals(java.util.List.of(first.getId(), third.getId()),
                reservationRepository.findByBookAndStatusOrderByQueuePositionAscIdAsc(book, "PENDING")
                        .stream().map(Reservation::getId).toList());
    }

    @Test
    void studentCanCancelOwnPendingReservation() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Student Own Cancellation", genre, 1, 0);
        Reservation reservation = saveReservation(book, "alice");

        mockMvc.perform(post("/reservations/cancel/" + reservation.getId())
                        .param("username", "alice")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals("CANCELLED", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void studentCannotCancelAnotherUsersReservation() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Other User Cancellation", genre, 1, 0);
        Reservation reservation = saveReservation(book, "bob");

        mockMvc.perform(post("/reservations/cancel/" + reservation.getId())
                        .param("username", "bob")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isBadRequest());

        assertEquals("PENDING", reservationRepository.findById(reservation.getId()).orElseThrow().getStatus());
    }

    @Test
    void usersCannotReturnOrPayAnotherUsersBorrow() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Example Book", genre, 3, 1);
        Borrow aliceBorrow = saveBorrow(book, "alice", LocalDate.now().minusDays(1), 5);
        Borrow bobBorrow = saveBorrow(book, "bob", LocalDate.now().plusDays(5), 5);

        mockMvc.perform(post("/borrow/return/" + bobBorrow.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/payments/pay-fine/" + bobBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertFalse(borrowRepository.findById(bobBorrow.getId()).orElseThrow().isReturned());
        org.junit.jupiter.api.Assertions.assertFalse(borrowRepository.findById(bobBorrow.getId()).orElseThrow().isFinePaid());
        org.junit.jupiter.api.Assertions.assertEquals(0, paymentRepository.count());

        mockMvc.perform(post("/borrow/return/" + aliceBorrow.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returned").value(true))
                .andExpect(jsonPath("$.fineAmount").value(5.0))
                .andExpect(jsonPath("$.finePaid").value(false));

        mockMvc.perform(post("/payments/pay-fine/" + aliceBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/pay-fine/" + aliceBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/pay-fine/" + aliceBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finePaid").value(true));
        assertEquals("admin", paymentRepository.findByBorrowId(aliceBorrow.getId()).orElseThrow().getRecordedBy());
        mockMvc.perform(post("/borrow/return/" + aliceBorrow.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/borrow/return/" + aliceBorrow.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void genreMutationsAreAdminOnlyAndGenreReadsRemainAvailableToMembers() throws Exception {
        mockMvc.perform(get("/genres").header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fiction\"}")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fiction\"}")
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Fiction"));
    }

    @Test
    void genreHierarchyCanBeCreatedReadUpdatedAndSafelyValidated() throws Exception {
        String admin = bearer(token("admin", "ADMIN"));
        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Science & Technology\"}").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.parentId").value(org.hamcrest.Matchers.nullValue()));
        Genre science = genreRepository.findAll().get(0);

        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fiction\"}").header("Authorization", admin))
                .andExpect(status().isOk());
        Genre fiction = genreRepository.findAll().stream()
                .filter(genre -> genre.getName().equals("Fiction")).findFirst().orElseThrow();

        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Programming\",\"parentId\":" + science.getId() + "}")
                        .header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").value(science.getId()))
                .andExpect(jsonPath("$.parentName").value("Science & Technology"));
        Genre programming = genreRepository.findAll().stream()
                .filter(genre -> genre.getName().equals("Programming")).findFirst().orElseThrow();
        assertEquals(science.getId(), programming.getParent().getId());

        mockMvc.perform(get("/genres").header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(org.hamcrest.Matchers.containsString("Science & Technology")))
                .andExpect(jsonPath("$[?(@.name == 'Programming')].parentId").value(org.hamcrest.Matchers.hasItem(science.getId().intValue())));

        mockMvc.perform(put("/genres/" + programming.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Programming\",\"parentId\":" + fiction.getId() + "}")
                        .header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.parentId").value(fiction.getId()));
        mockMvc.perform(put("/genres/" + programming.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Programming\",\"parentId\":null}")
                        .header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.parentId").value(org.hamcrest.Matchers.nullValue()));
        assertTrue(genreRepository.findById(programming.getId()).orElseThrow().getParent() == null);

        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Invalid parent\",\"parentId\":999999}")
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/genres/" + science.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Science & Technology\",\"parentId\":" + science.getId() + "}")
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());

        Genre child = new Genre();
        child.setName("Child");
        child.setParent(science);
        child = genreRepository.save(child);
        Genre grandchild = new Genre();
        grandchild.setName("Grandchild");
        grandchild.setParent(child);
        grandchild = genreRepository.save(grandchild);
        mockMvc.perform(put("/genres/" + science.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Science & Technology\",\"parentId\":" + grandchild.getId() + "}")
                        .header("Authorization", admin))
                .andExpect(status().isBadRequest());
        assertTrue(genreRepository.findById(science.getId()).orElseThrow().getParent() == null);
    }

    @Test
    void recursiveBookGenreFilterIncludesBooksAssignedToDescendantGenres() throws Exception {
        Genre root = saveGenre("Science");
        Genre child = new Genre();
        child.setName("Programming");
        child.setParent(root);
        child = genreRepository.save(child);
        saveBook("Child Genre Book", child, 1, 1);
        saveBook("Root Genre Book", root, 1, 1);

        mockMvc.perform(get("/books/books/genre-recursive/" + root.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void parentAndChildGenreFiltersReturnOnlyMatchingHierarchyBooks() throws Exception {
        Genre parent = saveGenre("Science & Technology");
        Genre programming = childGenre("Programming", parent);
        Genre ai = childGenre("Artificial Intelligence", parent);
        Genre fiction = saveGenre("Fiction");
        saveBook("Parent Assigned Book", parent, 1, 1);
        saveBook("Clean Code", programming, 1, 1);
        saveBook("AI Book", ai, 1, 1);
        saveBook("Fantasy Book", fiction, 1, 1);
        String authorization = bearer(token("alice", "USER"));

        mockMvc.perform(get("/books/genre/" + parent.getId()).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mockMvc.perform(get("/books/genre/" + programming.getId()).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
        mockMvc.perform(get("/books/genre/" + fiction.getId()).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Fantasy Book"));
    }

    @Test
    void parentGenreWithoutDirectBooksStillReturnsDescendantBooks() throws Exception {
        Genre parent = saveGenre("Science & Technology");
        Genre programming = childGenre("Programming", parent);
        saveBook("Clean Code", programming, 1, 1);

        mockMvc.perform(get("/books/genre/" + parent.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void textSearchCanBeCombinedWithParentGenreAndSearchesTitleAuthorAndIsbn() throws Exception {
        Genre parent = saveGenre("Science & Technology");
        Genre programming = childGenre("Programming", parent);
        Genre unrelated = saveGenre("Fiction");
        saveBookWithIsbn("Clean Code", "Robert Martin", "978-0-13-235088-4", programming);
        saveBookWithIsbn("Clean Architecture", "Robert Martin", "9780134494166", programming);
        saveBookWithIsbn("Clean Fantasy", "Robert Martin", "9780000000001", unrelated);
        String authorization = bearer(token("alice", "USER"));

        mockMvc.perform(get("/books/search").param("keyword", "Clean").param("genreId", parent.getId().toString())
                        .header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/books/search").param("isbn", "978-0-13-235088-4")
                        .header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
        mockMvc.perform(get("/books/search").param("author", "Martin").param("isbn", "978-0-13-235088-4")
                        .param("genreId", parent.getId().toString()).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Clean Code"));
    }

    @Test
    void duplicateIsbnCreationReturnsClearBadRequest() throws Exception {
        Genre genre = saveGenre("Fiction");
        String authorization = bearer(token("admin", "ADMIN"));
        BookRequest first = new BookRequest("Book One", "A. Author", "978-0-13-235088-4", 2, 2, genre.getId());
        BookRequest duplicate = new BookRequest("Book Two", "B. Author", "978 0 13 235088 4", 1, 1, genre.getId());
        mockMvc.perform(post("/admin/book").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isOk());
        BookRequest isbn10 = new BookRequest("ISBN Ten Edition", "C. Author", "0-13-235088-3", 1, 1, genre.getId());
        mockMvc.perform(post("/admin/book").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(isbn10)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/book").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(org.hamcrest.Matchers.containsString("ISBN already exists")));
    }

    @Test
    void bookUpdateRejectsAnotherBooksIsbnButAllowsKeepingItsOwn() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book first = saveBookWithIsbn("Book One", "A. Author", "9780132350884", genre);
        Book second = saveBookWithIsbn("Book Two", "B. Author", "9780134494166", genre);
        String authorization = bearer(token("admin", "ADMIN"));

        BookRequest keepOwn = new BookRequest("Book One Updated", "A. Author", "978-0-13-235088-4", 1, 1, genre.getId());
        mockMvc.perform(put("/admin/book/" + first.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(keepOwn)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.isbn").value("9780132350884"));

        BookRequest takeOther = new BookRequest("Book Two", "B. Author", "978 0 13 235088 4", 1, 1, genre.getId());
        mockMvc.perform(put("/admin/book/" + second.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(takeOther)))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(org.hamcrest.Matchers.containsString("ISBN already exists")));
    }

    @Test
    void concurrentRequestsCannotCreateBooksWithTheSameNormalizedIsbn() throws Exception {
        Genre genre = saveGenre("Fiction");
        String authorization = bearer(token("admin", "ADMIN"));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> {
                start.await();
                return createBookStatus(authorization, new BookRequest("Concurrent A", "A", "978-0-13-235088-4", 1, 1, genre.getId()));
            });
            Future<Integer> second = executor.submit(() -> {
                start.await();
                return createBookStatus(authorization, new BookRequest("Concurrent B", "B", "978 0 13 235088 4", 1, 1, genre.getId()));
            });
            start.countDown();
            int firstStatus = first.get();
            int secondStatus = second.get();
            assertTrue((firstStatus == 200 && secondStatus == 400) || (firstStatus == 400 && secondStatus == 200));
            assertEquals(1, bookRepository.findAll().stream()
                    .filter(book -> "9780132350884".equals(book.getIsbn())).count());
        } finally {
            executor.shutdownNow();
        }
    }

    private Genre childGenre(String name, Genre parent) {
        Genre child = new Genre();
        child.setName(name);
        child.setParent(parent);
        return genreRepository.save(child);
    }

    private Book saveBookWithIsbn(String title, String author, String isbn, Genre genre) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setIsbn(isbn);
        book.setTotalCopies(1);
        book.setAvailableCopies(1);
        book.setGenre(genre);
        return bookRepository.save(book);
    }

    private int createBookStatus(String authorization, BookRequest request) throws Exception {
        return mockMvc.perform(post("/admin/book").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void sensitiveCollectionsRequireAdminRole() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Example Book", genre, 1, 0);
        Borrow overdueBorrow = saveBorrow(book, "bob", LocalDate.now().minusDays(1), 5);
        saveReservation(book, "bob");

        assertUserForbiddenAndAdminAllowed("/payments/admin/all");
        assertUserForbiddenAndAdminAllowed("/borrow/overdue");
        mockMvc.perform(get("/reservations/queue/" + book.getId()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/reservations/queue/" + book.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/reservations/queue/" + book.getId())
                        .header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));

        org.junit.jupiter.api.Assertions.assertEquals("bob", overdueBorrow.getUsername());
    }

    @Test
    void protectedRequestsRejectMissingAuthentication() throws Exception {
        mockMvc.perform(get("/users/profile/alice")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/borrow/user/alice")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/genres").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Fiction\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanStillCreateBooksAndUseDashboardCollections() throws Exception {
        Genre genre = saveGenre("Fiction");
        String adminAuthorization = bearer(token("admin", "ADMIN"));
        String bookRequest = objectMapper.writeValueAsString(new BookRequest(
                "Admin Created Book", "A. Author", "isbn-test-1", 2, 2, genre.getId()));

        mockMvc.perform(post("/admin/book").header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content(bookRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Admin Created Book"));
        mockMvc.perform(get("/admin/books").header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/admin/dashboard").header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalBooks").value(1));
        Book fineBook = saveBook("Fine Book", genre, 1, 0);
        Borrow fineBorrow = saveBorrow(fineBook, "member", LocalDate.now().minusDays(1), 10);
        mockMvc.perform(post("/borrow/return/" + fineBorrow.getId())
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fineAmount").value(5.0));
        mockMvc.perform(get("/payments/admin/pending-fines").header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/payments/admin/pending-fines")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/pay-fine/" + fineBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finePaid").value(true));
        org.junit.jupiter.api.Assertions.assertEquals("RECORDED",
                paymentRepository.findByBorrowId(fineBorrow.getId()).orElseThrow().getPaymentStatus());
        org.junit.jupiter.api.Assertions.assertEquals("admin",
                paymentRepository.findByBorrowId(fineBorrow.getId()).orElseThrow().getRecordedBy());
        mockMvc.perform(get("/payments/admin/pending-fines").header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));

        Book onlineBook = saveBook("Online Fine Book", genre, 1, 0);
        Borrow onlineBorrow = saveBorrow(onlineBook, "member", LocalDate.now().minusDays(1), 0);
        mockMvc.perform(post("/borrow/return/" + onlineBorrow.getId()).header("Authorization", adminAuthorization))
                .andExpect(status().isOk());
        mockMvc.perform(post("/admin/pay-fine/" + onlineBorrow.getId()).param("paymentMethod", "ONLINE")
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.finePaid").value(true));
        org.junit.jupiter.api.Assertions.assertEquals("ONLINE",
                paymentRepository.findByBorrowId(onlineBorrow.getId()).orElseThrow().getPaymentMethod());
    }

    private void assertUserForbiddenAndAdminAllowed(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(path).header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(path).header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());
    }

    private User saveUser(String username, String email, Role role) {
        return saveUser(username, email, role, true);
    }

    private User saveUser(String username, String email, Role role, boolean active) {
        User user = new User();
        user.setName(username);
        user.setEmail(email);
        user.setUsername(username);
        user.setPassword("encoded-test-password");
        user.setRole(role);
        user.setJoinedDate(LocalDate.now());
        user.setActive(active);
        return userRepository.save(user);
    }

    private Genre saveGenre(String name) {
        Genre genre = new Genre();
        genre.setName(name);
        return genreRepository.save(genre);
    }

    private Book saveBook(String title, Genre genre, int total, int available) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor("A. Author");
        book.setIsbn("isbn-" + title.replace(' ', '-'));
        book.setTotalCopies(total);
        book.setAvailableCopies(available);
        book.setGenre(genre);
        return bookRepository.save(book);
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

    private Reservation saveReservation(Book book, String username) {
        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setUsername(username);
        reservation.setQueuePosition((int) reservationRepository.count() + 1);
        reservation.setStatus("PENDING");
        reservation.setReservedDate(LocalDate.now());
        return reservationRepository.save(reservation);
    }

    private Review saveReview(Book book, String username) {
        Review review = new Review();
        review.setBook(book);
        review.setUsername(username);
        review.setRating(4);
        review.setComment("Test review");
        review.setReviewDate(LocalDate.now());
        return reviewRepository.save(review);
    }

    private Payment savePayment(Borrow borrow, String username) {
        Payment payment = new Payment();
        payment.setBorrow(borrow);
        payment.setUsername(username);
        payment.setAmount(5);
        payment.setPaymentMethod("CASH");
        payment.setPaymentStatus("SUCCESS");
        payment.setPaymentDate(LocalDate.now());
        return paymentRepository.save(payment);
    }

    private String token(String username, String role) {
        return jwtUtil.generateToken(username, role);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record BookRequest(String title, String author, String isbn,
                               int totalCopies, int availableCopies, Long genreId) { }
}
