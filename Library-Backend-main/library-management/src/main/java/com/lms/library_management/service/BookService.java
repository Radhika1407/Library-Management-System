package com.lms.library_management.service;

import com.lms.library_management.dto.BookDTO;
import com.lms.library_management.entity.Book;

import java.util.List;

public interface BookService {
    Book createBook(BookDTO dt0);
    List<Book> getAllBooks();
    Book getBookById(Long id);
    List<Book> getBooksByGenre(Long genreId);
    List<Book> searchBooks(String keyword);
    public long getTotalBooks();
    Book updateBook(Long id, BookDTO dto);
    List<Book> getBooksByGenreRecursive(Long genreId);
    void deleteBook(Long id);
    List<Book> searchByAuthor(String author);
    List<Book> searchCatalog(String title, String author, String isbn, Long genreId);
}
