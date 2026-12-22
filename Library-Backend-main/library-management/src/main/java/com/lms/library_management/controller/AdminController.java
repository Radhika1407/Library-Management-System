package com.lms.library_management.controller;

import com.lms.library_management.dto.*;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.service.BookService;
import com.lms.library_management.service.BorrowService;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/admin")

public class AdminController {

    private final BookService bookService;
    private final BorrowService borrowService;

    public AdminController(BookService bookService,BorrowService borrowService)
    {   this.bookService=bookService;
        this.borrowService=borrowService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> getDashboard() {
        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("totalBooks", bookService.getTotalBooks());
        dashboard.put("activeBorrows", borrowService.getActiveBorrows());
        dashboard.put("overdueCount", borrowService.getOverdueCount());
        dashboard.put("totalRevenue", borrowService.getTotalRevenue());
        return dashboard;
    }


    @PostMapping("/book")
    public Book createBook(@RequestBody BookDTO dto) {
        return bookService.createBook(dto);
    }

    @PutMapping("/book/{id}")
    public Book updateBook(@PathVariable Long id, @RequestBody BookDTO dto) {
        return bookService.updateBook(id, dto);
    }

    @DeleteMapping("/book/{id}")
    public String deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return "Book deleted (soft)";
    }

    @GetMapping("/books")
    public List<Book> getAllBooks() {
        return bookService.getAllBooks();
    }

    @GetMapping("/borrow/history")
    public List<BorrowResponseDTO> getUserHistory(@RequestParam String username) {
        return borrowService.getBorrowHistory(username);
    }

    @GetMapping("/top-readers")
    public List<TopReaderDTO> getTopReaders() {

        int year = LocalDate.now().getYear();

        return borrowService.getTopReaders(year);
    }

    @GetMapping("/top-books")
    public List<TopBookDTO> getTopBooks(@RequestParam(required = false) Integer year) {

        if (year == null) {
            year = LocalDate.now().getYear(); // default current year
        }

        return borrowService.getMostBorrowedBooks(year);
    }

    @GetMapping("/overdue")
    public List<OverdueDTO> getOverdueUsers(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String book,
            @RequestParam(required = false) String sortBy
    ) {
        return borrowService.getOverdueDetails(username, book, sortBy);
    }

    @PostMapping("/pay-fine/{borrowId}")
    public Borrow payFine(@PathVariable Long borrowId) {
        return borrowService.payFine(borrowId);
    }
}
