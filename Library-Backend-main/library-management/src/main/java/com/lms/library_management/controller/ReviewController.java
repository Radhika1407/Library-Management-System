package com.lms.library_management.controller;

import com.lms.library_management.entity.Review;
import com.lms.library_management.service.ReviewService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // User submits review
    @PostMapping("/add")
    public Review addReview(
            @RequestParam String username,
            @RequestParam Long bookId,
            @RequestParam int rating,
            @RequestParam(required = false) String comment, Principal principal) {
        return reviewService.addReview(principal.getName(), bookId, rating, comment);
    }

    // Get all reviews for a book
    @GetMapping("/book/{bookId}")
    public List<Review> getBookReviews(@PathVariable Long bookId) {
        return reviewService.getReviewsForBook(bookId);
    }

    // Get average rating for a book
    @GetMapping("/book/{bookId}/rating")
    public Map<String, Object> getAverageRating(@PathVariable Long bookId) {
        double avg = reviewService.getAverageRating(bookId);
        return Map.of(
                "bookId", bookId,
                "averageRating", avg
        );
    }

    // Get all reviews by user
    @GetMapping("/user/{username}")
    public List<Review> getUserReviews(@PathVariable String username, Principal principal) {
        return reviewService.getUserReviews(principal.getName());
    }

    // Get top rated books
    @GetMapping("/top-rated")
    public List<Map<String, Object>> getTopRatedBooks() {
        return reviewService.getTopRatedBooks();
    }

    // Delete review
    @DeleteMapping("/{reviewId}")
    public String deleteReview(
            @PathVariable Long reviewId,
            @RequestParam String username, Principal principal) {
        reviewService.deleteReview(reviewId, principal.getName());
        return "Review deleted successfully";
    }
}
