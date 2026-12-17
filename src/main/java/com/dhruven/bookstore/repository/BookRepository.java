package com.dhruven.bookstore.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.dhruven.bookstore.entity.Book;

import jakarta.persistence.LockModeType;

@Repository
public interface BookRepository extends JpaRepository<Book, Long>
{
    Optional<Book> findByIsbn(String isbn);

    boolean existsByIsbn(String isbn);

    Page<Book> findByAuthorContainingIgnoreCase(
            String author, Pageable pageable);

    Page<Book> findByTitleContainingIgnoreCase(
            String title, Pageable pageable);

    Page<Book> findByCategoryIgnoreCase(
            String category, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.id = :id")
    Optional<Book> findByIdForUpdate(@Param("id") Long id);
}