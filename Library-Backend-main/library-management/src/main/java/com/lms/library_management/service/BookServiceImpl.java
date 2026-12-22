package com.lms.library_management.service;


import com.lms.library_management.dto.BookDTO;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Genre;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.GenreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final BorrowRepository borrowRepository;

    public BookServiceImpl(BookRepository bookRepository, GenreRepository genreRepository,
                           BorrowRepository borrowRepository) {
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
        this.borrowRepository = borrowRepository;
    }

    @Override
    public Book createBook(BookDTO dto) {
        if (dto.getTotalCopies() < 0) {
            throw new CustomException("Total copies cannot be negative");
        }

        Book book = new Book();
        book.setTitle(dto.getTitle());
        book.setAuthor(dto.getAuthor());
        book.setIsbn(dto.getIsbn());
        book.setTotalCopies(dto.getTotalCopies());
        book.setAvailableCopies(dto.getTotalCopies());

        Genre genre = genreRepository.findById(dto.getGenreId()).orElseThrow(() -> new CustomException("Genre not found"));
        book.setGenre(genre);
        return bookRepository.save(book);

    }

    @Override
    public List<Book> getAllBooks() {
        return bookRepository.findByActiveTrue();
    }

    @Override
    public Book getBookById(Long id)
    {
        return bookRepository.findById(id).orElseThrow(()->new CustomException("Book not found"));

    }

    @Override
    public List<Book> getBooksByGenre(Long genreId)
    {
         Genre genre=genreRepository.findById(genreId).orElseThrow(()->new CustomException("Genre not found"));
         return bookRepository.findByGenreAndActiveTrue(genre);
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

        book.setTitle(dto.getTitle());
        book.setAuthor(dto.getAuthor());
        book.setIsbn(dto.getIsbn());
        book.setTotalCopies(dto.getTotalCopies());
        book.setAvailableCopies(dto.getAvailableCopies());
        book.setGenre(genre);

        return bookRepository.save(book);
    }

    @Transactional
    @Override
    public void deleteBook(Long id) {

        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new CustomException("Book not found"));

        book.setActive(false); // soft delete
        bookRepository.save(book);
    }

    @Override
    public List<Book> searchByAuthor(String author) {
        return bookRepository.findByAuthorContainingIgnoreCaseAndActiveTrue(author);
    }

    @Override
    public List<Book> getBooksByGenreRecursive(Long genreId) {

        Genre root = genreRepository.findById(genreId)
                .orElseThrow(() -> new CustomException("Genre not found"));

        List<Genre> allGenres = new ArrayList<>();

        // get all subgenres
        collectSubGenres(root, allGenres);

        // include root also
        allGenres.add(root);

        return bookRepository.findByGenreInAndActiveTrue(allGenres);
    }

    private void collectSubGenres(Genre genre, List<Genre> list) {

        if (genre.getChildren() == null) return;

        for (Genre child : genre.getChildren()) {
            list.add(child);
            collectSubGenres(child, list); // recursion
        }
    }





}


