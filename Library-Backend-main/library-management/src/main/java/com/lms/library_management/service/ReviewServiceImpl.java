package com.lms.library_management.service;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Review;
import com.lms.library_management.exception.CustomException;
import com.lms.library_management.repository.BookRepository;
import com.lms.library_management.repository.BorrowRepository;
import com.lms.library_management.repository.ReviewRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final BorrowRepository borrowRepository;

    public ReviewServiceImpl(ReviewRepository reviewRepository,
                             BookRepository bookRepository,
                             BorrowRepository borrowRepository) {
        this.reviewRepository = reviewRepository;
        this.bookRepository = bookRepository;
        this.borrowRepository = borrowRepository;
    }

    @Override
    public Review addReview(String username, Long bookId, int rating, String comment) {

        // Step 1 - Find book
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));

        // Step 2 - Check if user actually borrowed this book
        boolean hasBorrowed = borrowRepository
                .findByUsername(username)
                .stream()
                .anyMatch(b -> b.getBook().getId().equals(bookId) && b.isReturned());

        if (!hasBorrowed) {
            throw new CustomException(
                    "You can only review books you have borrowed and returned"
            );
        }

        // Step 3 - Check if user already reviewed this book
        if (reviewRepository.existsByUsernameAndBook(username, book)) {
            throw new CustomException("You have already reviewed this book");
        }

        // Step 4 - Validate rating
        if (rating < 1 || rating > 5) {
            throw new CustomException("Rating must be between 1 and 5");
        }

        // Step 5 - Create review
        Review review = new Review();
        review.setUsername(username);
        review.setBook(book);
        review.setRating(rating);
        review.setComment(comment);
        review.setReviewDate(LocalDate.now());

        return reviewRepository.save(review);
    }

    @Override
    public List<Review> getReviewsForBook(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));
        return reviewRepository.findByBook(book);
    }

    @Override
    public double getAverageRating(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new CustomException("Book not found"));

        Double avg = reviewRepository.getAverageRating(book);

        // If no reviews yet → return 0
        return avg != null ? avg : 0.0;
    }

    @Override
    public List<Review> getUserReviews(String username) {
        return reviewRepository.findByUsername(username);
    }

    @Override
    public List<Map<String, Object>> getTopRatedBooks() {

        List<Object[]> results = reviewRepository.getTopRatedBooks();
        List<Map<String, Object>> list = new ArrayList<>();

        int rank = 1;
        for (Object[] row : results) {
            Map<String, Object> map = new HashMap<>();
            map.put("rank", rank++);
            map.put("title", row[0]);
            map.put("averageRating", row[1]);
            list.add(map);
        }

        return list;
    }

    @Override
    public void deleteReview(Long reviewId, String username) {

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new CustomException("Review not found"));

        // Only owner can delete their review
        if (!review.getUsername().equals(username)) {
            throw new CustomException("You can only delete your own review");
        }

        reviewRepository.delete(review);
    }
}