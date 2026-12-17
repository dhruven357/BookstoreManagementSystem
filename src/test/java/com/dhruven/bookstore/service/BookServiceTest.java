
package com.dhruven.bookstore.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.DuplicateIsbnException;
import com.dhruven.bookstore.exception.BookInUseException;
import com.dhruven.bookstore.exception.InvalidPaginationException;
import com.dhruven.bookstore.repository.BookRepository;
import com.dhruven.bookstore.repository.OrderItemRepository;

@ExtendWith(MockitoExtension.class)
public class BookServiceTest
{
    @Mock
    private BookRepository bookRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private BookService bookService;

    private Book book;

    @BeforeEach
    void setUp()
    {
        book = new Book();

        book.setId(2L);
        book.setTitle("Effective Java");
        book.setAuthor("Joshua Bloch");
        book.setIsbn("9780134685991");
        book.setCategory("Programming");
        book.setDescription("Java programming best practices");
        book.setPrice(new BigDecimal("599.00"));
        book.setStock(10);
    }

    // 1. Test Add Book Successfully

    @Test
    void testAddBookSuccessfully()
    {
        book.setId(null);

        // Arrange
        when(bookRepository.existsByIsbn(book.getIsbn()))
                .thenReturn(false);

        when(bookRepository.save(book))
                .thenAnswer(invocation -> {
                    Book savedBook = invocation.getArgument(0);
                    savedBook.setId(2L);
                    return savedBook;
                });

        // Act
        Book savedBook = bookService.addBook(book);

        // Assert
        assertNotNull(savedBook);
        assertEquals(2L, savedBook.getId());
        assertEquals("Effective Java", savedBook.getTitle());
        assertEquals("Joshua Bloch", savedBook.getAuthor());
        assertEquals("9780134685991", savedBook.getIsbn());
        assertEquals(new BigDecimal("599.00"), savedBook.getPrice());
        assertEquals(10, savedBook.getStock());

        verify(bookRepository, times(1))
                .existsByIsbn(book.getIsbn());

        verify(bookRepository, times(1))
                .save(book);
    }

    // 2. Test Duplicate ISBN Exception

    @Test
    void testAddBookDuplicateIsbn()
    {
        // Arrange
        when(bookRepository.existsByIsbn(book.getIsbn()))
                .thenReturn(true);

        // Act
        DuplicateIsbnException exception = assertThrows(
                DuplicateIsbnException.class,
                () -> bookService.addBook(book)
        );

        // Assert
        assertEquals(
                "ISBN already exists!",
                exception.getMessage()
        );

        verify(bookRepository, times(1))
                .existsByIsbn(book.getIsbn());

        verify(bookRepository, never())
                .save(any(Book.class));
    }

    // 3. Test Get All Books with Pagination

    @Test
    void testGetAllBooks()
    {
        // Arrange
        Pageable pageable = PageRequest.of(
                0, 10, Sort.by("id").ascending()
        );

        Page<Book> bookPage = new PageImpl<>(
                List.of(book), pageable, 1
        );

        when(bookRepository.findAll(pageable))
                .thenReturn(bookPage);

        // Act
        Page<Book> result = bookService.getAllBooks(0, 10);

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
        assertEquals(0, result.getNumber());
        assertEquals(10, result.getSize());

        assertEquals(
                "Effective Java",
                result.getContent().get(0).getTitle()
        );

        verify(bookRepository, times(1))
                .findAll(pageable);
    }

    // 4. Test Get Book by ID

    @Test
    void testGetBookById()
    {
        // Arrange
        Long bookId = 2L;

        when(bookRepository.findById(bookId))
                .thenReturn(Optional.of(book));

        // Act
        Book result = bookService.getBookById(bookId);

        // Assert
        assertNotNull(result);
        assertEquals(bookId, result.getId());
        assertEquals("Effective Java", result.getTitle());
        assertEquals("Joshua Bloch", result.getAuthor());
        assertEquals("9780134685991", result.getIsbn());
        assertEquals(new BigDecimal("599.00"), result.getPrice());
        assertEquals(10, result.getStock());

        verify(bookRepository, times(1))
                .findById(bookId);
    }

    // 5. Test Book Not Found by ID

    @Test
    void testGetBookByIdNotFound()
    {
        // Arrange
        Long bookId = 99999L;

        when(bookRepository.findById(bookId))
                .thenReturn(Optional.empty());

        // Act
        BookNotFoundException exception = assertThrows(
                BookNotFoundException.class,
                () -> bookService.getBookById(bookId)
        );

        // Assert
        assertEquals(
                "Book not found with ID: " + bookId,
                exception.getMessage()
        );

        verify(bookRepository, times(1))
                .findById(bookId);
    }

    // 6. Test Get Book by ISBN

    @Test
    void testGetBookByIsbn()
    {
        // Arrange
        String isbn = "9780134685991";

        when(bookRepository.findByIsbn(isbn))
                .thenReturn(Optional.of(book));

        // Act
        Book result = bookService.getBookByIsbn(isbn);

        // Assert
        assertNotNull(result);
        assertEquals(isbn, result.getIsbn());
        assertEquals("Effective Java", result.getTitle());

        verify(bookRepository, times(1))
                .findByIsbn(isbn);
    }

    // 7. Test Update Book Successfully

    @Test
    void testUpdateBook()
    {
        // Arrange
        Long bookId = 2L;

        Book updatedBook = new Book();

        updatedBook.setTitle("Effective Java - Updated");
        updatedBook.setAuthor("Joshua Bloch");
        updatedBook.setIsbn("9780134685991");
        updatedBook.setCategory("Java Programming");
        updatedBook.setDescription("Updated book description");
        updatedBook.setPrice(new BigDecimal("699.00"));
        updatedBook.setStock(20);

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(bookRepository.save(book))
                .thenReturn(book);

        // Act
        Book result = bookService.updateBook(
                bookId, updatedBook
        );

        // Assert
        assertNotNull(result);
        assertEquals(bookId, result.getId());
        assertEquals("Effective Java - Updated", result.getTitle());
        assertEquals("Joshua Bloch", result.getAuthor());
        assertEquals("9780134685991", result.getIsbn());
        assertEquals("Java Programming", result.getCategory());
        assertEquals("Updated book description", result.getDescription());
        assertEquals(new BigDecimal("699.00"), result.getPrice());
        assertEquals(20, result.getStock());

        verify(bookRepository, times(1))
                .findByIdForUpdate(bookId);

        verify(bookRepository, never())
                .existsByIsbn(updatedBook.getIsbn());

        verify(bookRepository, times(1))
                .save(book);
    }

    // 8. Test Delete Book Successfully

    @Test
    void testDeleteBook()
    {
        // Arrange
        Long bookId = 2L;

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(orderItemRepository.existsByBookId(bookId))
                .thenReturn(false);

        // Act
        bookService.deleteBook(bookId);

        // Assert
        verify(bookRepository, times(1))
                .findByIdForUpdate(bookId);

        verify(orderItemRepository, times(1))
                .existsByBookId(bookId);

        verify(bookRepository, times(1))
                .delete(book);
    }

    // 9. Test Delete Book Associated with Orders

    @Test
    void testDeleteBookInUse()
    {
        // Arrange
        Long bookId = 2L;

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(orderItemRepository.existsByBookId(bookId))
                .thenReturn(true);

        // Act
        BookInUseException exception = assertThrows(
                BookInUseException.class,
                () -> bookService.deleteBook(bookId)
        );

        // Assert
        assertEquals(
                "Cannot delete book because it is associated with existing orders",
                exception.getMessage()
        );

        verify(orderItemRepository, times(1))
                .existsByBookId(bookId);

        verify(bookRepository, never())
                .delete(any(Book.class));
    }

    // 10. Test Search Books by Title

    @Test
    void testSearchByTitle()
    {
        // Arrange
        String title = "effective";

        Pageable pageable = PageRequest.of(
                0, 10, Sort.by("id").ascending()
        );

        Page<Book> bookPage = new PageImpl<>(
                List.of(book), pageable, 1
        );

        when(bookRepository.findByTitleContainingIgnoreCase(
                title, pageable))
                .thenReturn(bookPage);

        // Act
        Page<Book> result = bookService.searchByTitle(
                title, 0, 10
        );

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                "Effective Java",
                result.getContent().get(0).getTitle()
        );

        verify(bookRepository, times(1))
                .findByTitleContainingIgnoreCase(title, pageable);
    }

    // 11. Test Search Books by Author

    @Test
    void testSearchByAuthor()
    {
        // Arrange
        String author = "joshua";

        Pageable pageable = PageRequest.of(
                0, 10, Sort.by("id").ascending()
        );

        Page<Book> bookPage = new PageImpl<>(
                List.of(book), pageable, 1
        );

        when(bookRepository.findByAuthorContainingIgnoreCase(
                author, pageable))
                .thenReturn(bookPage);

        // Act
        Page<Book> result = bookService.searchByAuthor(
                author, 0, 10
        );

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                "Joshua Bloch",
                result.getContent().get(0).getAuthor()
        );

        verify(bookRepository, times(1))
                .findByAuthorContainingIgnoreCase(author, pageable);
    }

    // 12. Test Filter Books by Category

    @Test
    void testFilterByCategory()
    {
        // Arrange
        String category = "Programming";

        Pageable pageable = PageRequest.of(
                0, 10, Sort.by("id").ascending()
        );

        Page<Book> bookPage = new PageImpl<>(
                List.of(book), pageable, 1
        );

        when(bookRepository.findByCategoryIgnoreCase(
                category, pageable))
                .thenReturn(bookPage);

        // Act
        Page<Book> result = bookService.filterByCategory(
                category, 0, 10
        );

        // Assert
        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        assertEquals(
                "Programming",
                result.getContent().get(0).getCategory()
        );

        verify(bookRepository, times(1))
                .findByCategoryIgnoreCase(category, pageable);
    }

    // 13. Test Invalid Pagination

    @Test
    void testInvalidPagination()
    {
        // Test negative page number
        InvalidPaginationException pageException = assertThrows(
                InvalidPaginationException.class,
                () -> bookService.getAllBooks(-1, 10)
        );

        assertEquals(
                "Page number cannot be negative",
                pageException.getMessage()
        );

        // Test zero page size
        InvalidPaginationException sizeException = assertThrows(
                InvalidPaginationException.class,
                () -> bookService.getAllBooks(0, 0)
        );

        assertEquals(
                "Page size must be between 1 and 100",
                sizeException.getMessage()
        );

        // Test negative page size
        assertThrows(
                InvalidPaginationException.class,
                () -> bookService.getAllBooks(0, -5)
        );

        // Test page size greater than 100
        assertThrows(
                InvalidPaginationException.class,
                () -> bookService.getAllBooks(0, 101)
        );

        verifyNoInteractions(
                bookRepository,
                orderItemRepository
        );
    }
}
