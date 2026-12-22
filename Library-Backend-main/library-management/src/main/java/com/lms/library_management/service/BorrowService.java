package com.lms.library_management.service;

import com.lms.library_management.dto.*;
import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;

import java.util.List;

public interface BorrowService {
    Borrow borrowBook(BorrowDTO dto);
    Borrow returnBook(Long borrowId, String username);
    List<Borrow> getUserBorrowedBooks(String username);
    public List<Borrow> getOverdueBooks();
    public double getTotalFine(String username);
    public long getActiveBorrows();
    public long getOverdueCount();
    public double getTotalRevenue();
    public List<BorrowResponseDTO> getBorrowHistory(String username);
    List<TopReaderDTO> getTopReaders(int year);
    List<TopBookDTO> getMostBorrowedBooks(int year);

    List<OverdueDTO> getOverdueDetails(String username, String book, String sortBy);
    Borrow payFine(Long borrowId);

}
