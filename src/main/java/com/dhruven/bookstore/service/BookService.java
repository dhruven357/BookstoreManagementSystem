package com.dhruven.bookstore.service;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.DuplicateIsbnException;
import com.dhruven.bookstore.exception.InvalidPaginationException;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.repository.BookRepository;
import org.springframework.transaction.annotation.Transactional;

import com.dhruven.bookstore.repository.OrderItemRepository;

import com.dhruven.bookstore.exception.BookInUseException;

@Service
public class BookService 
{
	private final BookRepository bookRepository;
	private final OrderItemRepository orderItemRepository;

	public BookService(
	        BookRepository bookRepository,
	        OrderItemRepository orderItemRepository)
	{
	    this.bookRepository = bookRepository;
	    this.orderItemRepository = orderItemRepository;
	}
    
    public Book addBook(Book book)
    {
        if (bookRepository.existsByIsbn(book.getIsbn()))
        {
            throw new DuplicateIsbnException("ISBN already exists!");
        }

        return bookRepository.save(book);
    }
    
    public Page<Book> getAllBooks(int page, int size)
    {
    	validatePagination(page, size);
    	 
        Pageable pageable = PageRequest.of(
                page, size, Sort.by("id").ascending());

        return bookRepository.findAll(pageable);
    }
    
    public Book getBookById(Long id)
    {
        return bookRepository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(
                        "Book not found with ID: " + id));
    }
    
    public Book getBookByIsbn(String isbn)
    {
        return bookRepository.findByIsbn(isbn)
                .orElseThrow(() -> new BookNotFoundException(
                        "Book not found with ISBN: " + isbn));
    }
    
    @Transactional
    public Book updateBook(Long id, Book updatedBook)
    {
        // Find and lock existing book
        Book existingBook = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new BookNotFoundException(
                                "Book not found with ID: " + id));

        // Prevent duplicate ISBN
        if (!existingBook.getIsbn().equals(updatedBook.getIsbn())
                && bookRepository.existsByIsbn(updatedBook.getIsbn()))
        {
            throw new DuplicateIsbnException("ISBN already exists!");
        }

        // Update book details
        existingBook.setTitle(updatedBook.getTitle());
        existingBook.setAuthor(updatedBook.getAuthor());
        existingBook.setIsbn(updatedBook.getIsbn());
        existingBook.setCategory(updatedBook.getCategory());
        existingBook.setDescription(updatedBook.getDescription());
        existingBook.setPrice(updatedBook.getPrice());
        existingBook.setStock(updatedBook.getStock());

        return bookRepository.save(existingBook);
    }
    
    @Transactional
    public void deleteBook(Long id)
    {
        // Find and lock book
        Book book = bookRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new BookNotFoundException(
                                "Book not found with ID: " + id));

        // Check existing order history
        if (orderItemRepository.existsByBookId(id))
        {
            throw new BookInUseException(
                    "Cannot delete book because it is associated "
                    + "with existing orders");
        }

        bookRepository.delete(book);
    }
    
    public Page<Book> searchByTitle(String title, int page, int size)
    {
    	validatePagination(page, size);
    	 
        Pageable pageable = PageRequest.of(
                page, size, Sort.by("id").ascending());

        return bookRepository.findByTitleContainingIgnoreCase(
                title, pageable);
    }
    
    public Page<Book> searchByAuthor(String author, int page, int size)
    {
    	validatePagination(page, size);
    	 
        Pageable pageable = PageRequest.of(
                page, size, Sort.by("id").ascending());

        return bookRepository.findByAuthorContainingIgnoreCase(
                author, pageable);
    }
    
    public Page<Book> filterByCategory(String category, int page, int size)
    {
    	validatePagination(page, size);
    	 
        Pageable pageable = PageRequest.of(
                page, size, Sort.by("id").ascending());

        return bookRepository.findByCategoryIgnoreCase(
                category, pageable);
    }
    
    private void validatePagination(int page, int size)
    {
        if (page < 0)
        {
            throw new InvalidPaginationException(
                    "Page number cannot be negative");
        }

        if (size < 1 || size > 100)
        {
            throw new InvalidPaginationException(
                    "Page size must be between 1 and 100");
        }
    }
    
    
}
