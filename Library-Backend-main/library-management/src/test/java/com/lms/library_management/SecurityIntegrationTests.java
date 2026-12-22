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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        org.junit.jupiter.api.Assertions.assertEquals("alice", aliceReservation.getUsername());
        org.junit.jupiter.api.Assertions.assertEquals(2, userRepository.count());
        org.junit.jupiter.api.Assertions.assertTrue(reservationRepository.findAll().stream()
                .anyMatch(reservation -> reservation.getBook().getId().equals(outOfStockBook.getId())
                        && reservation.getUsername().equals("alice")));
    }

    @Test
    void usersCannotReturnOrPayAnotherUsersBorrow() throws Exception {
        Genre genre = saveGenre("Fiction");
        Book book = saveBook("Example Book", genre, 3, 1);
        Borrow aliceBorrow = saveBorrow(book, "alice", LocalDate.now().minusDays(1), 5);
        Borrow bobBorrow = saveBorrow(book, "bob", LocalDate.now().plusDays(5), 5);

        mockMvc.perform(post("/borrow/return/" + bobBorrow.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/payments/pay-fine/" + bobBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isBadRequest());

        org.junit.jupiter.api.Assertions.assertFalse(borrowRepository.findById(bobBorrow.getId()).orElseThrow().isReturned());
        org.junit.jupiter.api.Assertions.assertFalse(borrowRepository.findById(bobBorrow.getId()).orElseThrow().isFinePaid());
        org.junit.jupiter.api.Assertions.assertEquals(0, paymentRepository.count());

        mockMvc.perform(post("/payments/pay-fine/" + aliceBorrow.getId())
                        .param("paymentMethod", "CASH")
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.paymentStatus").value("RECORDED"));
        mockMvc.perform(post("/borrow/return/" + aliceBorrow.getId())
                        .header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isOk());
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
        mockMvc.perform(post("/admin/pay-fine/" + fineBorrow.getId())
                        .header("Authorization", adminAuthorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finePaid").value(true));
        org.junit.jupiter.api.Assertions.assertEquals("RECORDED",
                paymentRepository.findByBorrowId(fineBorrow.getId()).orElseThrow().getPaymentStatus());
    }

    private void assertUserForbiddenAndAdminAllowed(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(path).header("Authorization", bearer(token("alice", "USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(path).header("Authorization", bearer(token("admin", "ADMIN"))))
                .andExpect(status().isOk());
    }

    private User saveUser(String username, String email, Role role) {
        User user = new User();
        user.setName(username);
        user.setEmail(email);
        user.setUsername(username);
        user.setPassword("encoded-test-password");
        user.setRole(role);
        user.setJoinedDate(LocalDate.now());
        user.setActive(true);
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
