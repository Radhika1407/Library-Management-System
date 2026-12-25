package com.lms.library_management.service;


import com.lms.library_management.dto.BookDTO;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Genre;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.GenreRepository;
import com.lms.library_management.repository.ReservationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final BorrowRepository borrowRepository;
    private final ReservationRepository reservationRepository;

    public BookServiceImpl(BookRepository bookRepository, GenreRepository genreRepository,
                           BorrowRepository borrowRepository, ReservationRepository reservationRepository) {
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
        this.borrowRepository = borrowRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional
    public Book createBook(BookDTO dto) {
        if (dto.getTotalCopies() < 0) {
            throw new CustomException("Total copies cannot be negative");
        }

        String isbn = normalizeRequiredIsbn(dto.getIsbn());
        ensureIsbnAvailable(isbn, null);

        Book book = new Book();
        book.setTitle(dto.getTitle());
        book.setAuthor(dto.getAuthor());
        book.setIsbn(isbn);
        book.setTotalCopies(dto.getTotalCopies());
        book.setAvailableCopies(dto.getTotalCopies());

        Genre genre = genreRepository.findById(dto.getGenreId()).orElseThrow(() -> new CustomException("Genre not found"));
        book.setGenre(genre);
        return saveBookWithUniqueIsbn(book);

    }

    @Override
    public List<Book> getAllBooks() {
        return bookRepository.findByActiveTrue();
    }

    @Override
    public Book getBookById(Long id)
    {
        Book book = bookRepository.findById(id).orElseThrow(() -> new CustomException("Book not found"));
        if (!book.isActive()) throw new CustomException("Book not found");
        return book;

    }

    @Override
    public List<Book> getBooksByGenre(Long genreId)
    {
         return getBooksByGenreRecursive(genreId);
    }

    @Override
    public List<Book> searchBooks(String keyword) {
        return bookRepository.findByTitleContainingIgnoreCaseAndActiveTrue(keyword);
    }
    @Override
    public long getTotalBooks() {
        return bookRepository.count();
    }

    @Override
    @Transactional
    public Book updateBook(Long id, BookDTO dto) {

        Book book = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CustomException("Book not found"));

        if (dto.getTotalCopies() < 0 || dto.getAvailableCopies() < 0
                || dto.getAvailableCopies() > dto.getTotalCopies()) {
            throw new CustomException("Book copy counts are invalid");
        }

        long activeBorrows = borrowRepository.countByBookAndReturnedFalse(book);
        if (dto.getTotalCopies() != dto.getAvailableCopies() + activeBorrows) {
            throw new CustomException("Total copies must equal available copies plus active borrows");
        }

        Genre genre = genreRepository.findById(dto.getGenreId())
                .orElseThrow(() -> new CustomException("Genre not found"));

        String isbn = normalizeRequiredIsbn(dto.getIsbn());
        ensureIsbnAvailable(isbn, book.getId());

        book.setTitle(dto.getTitle());
        book.setAuthor(dto.getAuthor());
        book.setIsbn(isbn);
        book.setTotalCopies(dto.getTotalCopies());
        book.setAvailableCopies(dto.getAvailableCopies());
        book.setGenre(genre);

        return saveBookWithUniqueIsbn(book);
    }

    @Transactional
    @Override
    public void deleteBook(Long id) {

        Book book = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CustomException("Book not found"));

        if (borrowRepository.countByBookAndReturnedFalse(book) > 0) {
            throw new CustomException("Cannot delete a book with active borrowings");
        }
        if (reservationRepository.countByBookAndStatus(book, "PENDING") > 0) {
            throw new CustomException("Cannot delete a book with pending reservations");
        }

        book.setActive(false); // soft delete
        bookRepository.saveAndFlush(book);
    }

    @Override
    public List<Book> searchByAuthor(String author) {
        return bookRepository.findByAuthorContainingIgnoreCaseAndActiveTrue(author);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Book> getBooksByGenreRecursive(Long genreId) {

        Genre root = genreRepository.findById(genreId)
                .orElseThrow(() -> new CustomException("Genre not found"));

        List<Genre> allGenres = new ArrayList<>();

        // get all subgenres
        collectSubGenres(root, allGenres, new HashSet<>());

        // include root also
        allGenres.add(root);

        return bookRepository.findByGenreInAndActiveTrue(allGenres);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Book> searchCatalog(String title, String author, String isbn, Long genreId) {
        String normalizedTitle = normalizeSearchValue(title);
        String normalizedAuthor = normalizeSearchValue(author);
        String normalizedIsbn = normalizeSearchIsbn(isbn);
        if (genreId == null) {
            return bookRepository.searchActiveBooks(normalizedTitle, normalizedAuthor, normalizedIsbn);
        }

        Genre root = genreRepository.findById(genreId)
                .orElseThrow(() -> new CustomException("Genre not found"));
        List<Genre> genres = new ArrayList<>();
        collectSubGenres(root, genres, new HashSet<>());
        genres.add(root);
        return bookRepository.searchActiveBooksInGenres(normalizedTitle, normalizedAuthor, normalizedIsbn, genres);
    }

    private void collectSubGenres(Genre genre, List<Genre> list, Set<Long> visited) {
        if (genre.getId() != null && !visited.add(genre.getId())) return;

        if (genre.getChildren() == null) return;

        for (Genre child : genre.getChildren()) {
            list.add(child);
            collectSubGenres(child, list, visited);
        }
    }

    private String normalizeRequiredIsbn(String isbn) {
        String normalized = normalizeSearchIsbn(isbn);
        if (normalized == null || normalized.isBlank()) {
            throw new CustomException("ISBN is required");
        }
        return normalized;
    }

    private String normalizeSearchIsbn(String isbn) {
        if (isbn == null) return null;
        String normalized = isbn.strip().replaceAll("[\\s\\p{Z}-]+", "").toUpperCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }

    private String normalizeSearchValue(String value) {
        if (value == null || value.isBlank()) return null;
        return value.strip();
    }

    private void ensureIsbnAvailable(String isbn, Long currentBookId) {
        boolean duplicate = bookRepository.findAllByIsbnIsNotNull().stream()
                .anyMatch(existing -> !existing.getId().equals(currentBookId)
                        && isbn.equals(normalizeSearchIsbn(existing.getIsbn())));
        if (duplicate) throw new CustomException("A book with this ISBN already exists");
    }

    private Book saveBookWithUniqueIsbn(Book book) {
        try {
            return bookRepository.saveAndFlush(book);
        } catch (DataIntegrityViolationException exception) {
            if (isIsbnConstraintViolation(exception)) {
                throw new CustomException("A book with this ISBN already exists");
            }
            throw exception;
        }
    }

    private boolean isIsbnConstraintViolation(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains("uk_book_isbn")) return true;
            current = current.getCause();
        }
        return false;
    }





}


