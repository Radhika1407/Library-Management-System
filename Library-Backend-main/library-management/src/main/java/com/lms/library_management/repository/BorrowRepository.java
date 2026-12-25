package com.lms.library_management.repository;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Borrow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.time.LocalDate;
import java.util.List;

public interface BorrowRepository extends JpaRepository<Borrow,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Borrow b where b.id = :id")
    java.util.Optional<Borrow> findByIdForUpdate(@Param("id") Long id);

    boolean existsByUsernameAndBookAndReturnedFalse(String username, Book book);
    long countByBookAndReturnedFalse(Book book);
    long countByUsernameAndReturnedFalse(String username);
    List<Borrow> findByUsernameAndReturnedFalse(String username);
    List<Borrow> findByReturnedFalse();
    List<Borrow> findByDueDateBeforeAndReturnedFalse(LocalDate date);
    List<Borrow> findByUsername(String username);
    List<Borrow> findByReturnedTrueAndFinePaidFalseAndFineAmountGreaterThanOrderByReturnDateAscIdAsc(double fineAmount);
    long countByReturnedFalse();
    long countByDueDateBeforeAndReturnedFalse(LocalDate date);
    List<Borrow> findAll();

    @Query("SELECT b.username, COUNT(b) FROM Borrow b " +
            "WHERE FUNCTION('YEAR', b.borrowDate) = :year " +
            "GROUP BY b.username " +
            "ORDER BY COUNT(b) DESC")
    List<Object[]> getTopReadersByYear(int year);

    @Query("SELECT b.book.title, COUNT(b) FROM Borrow b " +
            "GROUP BY b.book.title " +
            "ORDER BY COUNT(b) DESC")
    List<Object[]> getMostBorrowedBooks();

    @Query("SELECT b.book.title, COUNT(b) FROM Borrow b " +
            "WHERE FUNCTION('YEAR', b.borrowDate) = :year " +
            "GROUP BY b.book.title " +
            "ORDER BY COUNT(b) DESC")
    List<Object[]> getMostBorrowedBooksByYear(int year);

}
