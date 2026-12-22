package com.lms.library_management.controller;

import com.lms.library_management.dto.BorrowDTO;
import com.lms.library_management.entity.Borrow;
import com.lms.library_management.service.BorrowService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

import java.util.List;

@RestController
@RequestMapping("/borrow")
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService)
    {
        this.borrowService=borrowService;
    }

    @PostMapping
    public Borrow borrowBook(@RequestBody BorrowDTO dto, Principal principal)
    {
        dto.setUserName(principal.getName());
        return borrowService.borrowBook(dto);
    }

    @PostMapping("/return/{id}")
    public Borrow returnBook(@PathVariable Long id, Principal principal)
    {
        return borrowService.returnBook(id, principal.getName());
    }

    @GetMapping("/user/{username}")
    public List<Borrow> getUserBooks(@PathVariable String username, Principal principal) {
        return borrowService.getUserBorrowedBooks(principal.getName());
    }
    @GetMapping("/overdue")
    public List<Borrow> getOverdueBooks() {
        return borrowService.getOverdueBooks();
    }

    @GetMapping("/fine/{username}")
    public double getFine(@PathVariable String username, Principal principal) {
        return borrowService.getTotalFine(principal.getName());
    }
}
