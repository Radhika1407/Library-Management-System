package com.lms.library_management.controller;

import com.lms.library_management.dto.BookDTO;
import com.lms.library_management.entity.Book;
import com.lms.library_management.service.BookService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService)
    {
        this.bookService=bookService;
    }

    @PostMapping
    public Book createBook(@RequestBody BookDTO dto)
    {
        return bookService.createBook(dto);
    }

    @GetMapping
    public List<Book> getAllBooks()
    {
        return bookService.getAllBooks();
    }

    @GetMapping("/{id}")
    public Book getBookById(@PathVariable Long id)
    {
        return bookService.getBookById(id);
    }

    @GetMapping("/genre/{genreId}")
    public List<Book> getBooksByGenre(@PathVariable Long genreId)
    {
        return bookService.getBooksByGenreRecursive(genreId);
    }

    @GetMapping("/search")
    public List<Book> searchBooks(@RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) String author,
                                  @RequestParam(required = false) String isbn,
                                  @RequestParam(required = false) Long genreId) {
        return bookService.searchCatalog(keyword, author, isbn, genreId);
    }

    @GetMapping("/books/genre-recursive/{genreId}")
    public List<Book> getBooksRecursive(@PathVariable Long genreId) {
        return bookService.getBooksByGenreRecursive(genreId);
    }

    @GetMapping("/search/author")
    public List<Book> searchByAuthor(@RequestParam String author) {
        return bookService.searchByAuthor(author);
    }

}
