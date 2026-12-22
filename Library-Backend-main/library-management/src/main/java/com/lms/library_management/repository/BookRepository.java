package com.lms.library_management.repository;

import com.lms.library_management.entity.Book;
import com.lms.library_management.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

}
