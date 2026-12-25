package com.lms.library_management.repository;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface BookRepository  extends JpaRepository<Book,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);

    // By Genre
    List<Book> findByGenreAndActiveTrue(Genre genre);

    // By Keyword
    List<Book> findByTitleContainingIgnoreCaseAndActiveTrue(String keyword);

    // By Genre + Keyword
    List<Book> findByGenreAndTitleContainingIgnoreCaseAndActiveTrue(Genre genre, String keyword);
    List<Book> findByActiveTrue();
    List<Book> findByGenreInAndActiveTrue(List<Genre> genres);
    List<Book> findByAuthorContainingIgnoreCaseAndActiveTrue(String author);

    @Query("select b from Book b where b.active = true " +
            "and (:title is null or lower(coalesce(b.title, '')) like lower(concat('%', :title, '%'))) " +
            "and (:author is null or lower(coalesce(b.author, '')) like lower(concat('%', :author, '%'))) " +
            "and (:isbn is null or lower(replace(replace(coalesce(b.isbn, ''), '-', ''), ' ', '')) like lower(concat('%', :isbn, '%'))) " +
            "order by b.title")
    List<Book> searchActiveBooks(@Param("title") String title,
                                 @Param("author") String author,
                                 @Param("isbn") String isbn);

    @Query("select b from Book b where b.active = true and b.genre in :genres " +
            "and (:title is null or lower(coalesce(b.title, '')) like lower(concat('%', :title, '%'))) " +
            "and (:author is null or lower(coalesce(b.author, '')) like lower(concat('%', :author, '%'))) " +
            "and (:isbn is null or lower(replace(replace(coalesce(b.isbn, ''), '-', ''), ' ', '')) like lower(concat('%', :isbn, '%'))) " +
            "order by b.title")
    List<Book> searchActiveBooksInGenres(@Param("title") String title,
                                         @Param("author") String author,
                                         @Param("isbn") String isbn,
                                         @Param("genres") List<Genre> genres);

    List<Book> findAllByIsbnIsNotNull();

}
