package com.lms.library_management.service;

import com.lms.library_management.entity.Review;

import java.util.List;
import java.util.Map;

public interface ReviewService {

    // User submits a review
    Review addReview(String username, Long bookId, int rating, String comment);

    // Get all reviews for a book
    List<Review> getReviewsForBook(Long bookId);

    // Get average rating for a book
    double getAverageRating(Long bookId);

    // Get all reviews by a user
    List<Review> getUserReviews(String username);

    // Get top rated books
    List<Map<String, Object>> getTopRatedBooks();

    // Delete review (Admin or own review)
    void deleteReview(Long reviewId, String username);
}