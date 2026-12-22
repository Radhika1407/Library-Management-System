package com.lms.library_management.repository;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Get all reviews for a book
    List<Review> findByBook(Book book);

    // Check if user already reviewed this book
    boolean existsByUsernameAndBook(String username, Book book);

    // Get all reviews by username
    List<Review> findByUsername(String username);

    // Calculate average rating for a book
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.book = :book")
    Double getAverageRating(Book book);

    // Get top rated books
    @Query("SELECT r.book.title, AVG(r.rating) as avgRating " +
            "FROM Review r GROUP BY r.book.title " +
            "ORDER BY avgRating DESC")
    List<Object[]> getTopRatedBooks();
}