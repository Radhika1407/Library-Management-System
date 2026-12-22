package com.lms.library_management.repository;

import com.lms.library_management.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.username = :username")
    Optional<User> findByUsernameForUpdate(@Param("username") String username);

    // Find by email (for login)
    Optional<User> findByEmail(String email);

    // Find by username (for login + borrow linking)
    Optional<User> findByUsername(String username);

    // Check if email already exists (for registration)
    boolean existsByEmail(String email);

    // Check if username already exists (for registration)
    boolean existsByUsername(String username);
}
