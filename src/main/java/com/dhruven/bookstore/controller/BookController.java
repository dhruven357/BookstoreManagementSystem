
package com.dhruven.bookstore.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.service.BookService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/books")
@Tag(
    name = "Book Management",
    description = "APIs for managing, searching and browsing books"
)
public class BookController
{
    private final BookService bookService;

    public BookController(BookService bookService)
    {
        this.bookService = bookService;
    }

    // 1. Add Book

    @Operation(
        summary = "Add a new book",
        description = "Allows an admin to add a new book to the bookstore"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Book created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid book details"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "409", description = "ISBN already exists")
    })
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping
    public ResponseEntity<Book> addBook(
            @Valid @RequestBody Book book)
    {
        book.setId(null);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(bookService.addBook(book));
    }

    // 2. Get All Books

    @Operation(
        summary = "Get all books",
        description = "Retrieve all book records with pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Books retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    })
    @GetMapping
    public ResponseEntity<Page<Book>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size)
    {
        return ResponseEntity.ok(
                bookService.getAllBooks(page, size)
        );
    }

    // 3. Get Book by ID

    @Operation(
        summary = "Get book by ID",
        description = "Retrieve a specific book using its unique ID"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Book found"),
        @ApiResponse(responseCode = "400", description = "Invalid book ID"),
        @ApiResponse(responseCode = "404", description = "Book not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<Book> getBookById(
            @PathVariable("id") Long id)
    {
        Book book = bookService.getBookById(id);

        return ResponseEntity.ok(book);
    }

    // 4. Get Book by ISBN

    @Operation(
        summary = "Get book by ISBN",
        description = "Retrieve a book using its unique ISBN"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Book found"),
        @ApiResponse(responseCode = "404", description = "Book not found")
    })
    @GetMapping("/isbn/{isbn}")
    public ResponseEntity<Book> getBookByIsbn(
            @PathVariable("isbn") String isbn)
    {
        Book book = bookService.getBookByIsbn(isbn);

        return ResponseEntity.ok(book);
    }

    // 5. Update Book

    @Operation(
        summary = "Update an existing book",
        description = "Allows an admin to update book details"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Book updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid book details or ID"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Book not found"),
        @ApiResponse(responseCode = "409", description = "ISBN already exists")
    })
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    public ResponseEntity<Book> updateBook(
            @PathVariable("id") Long id,
            @Valid @RequestBody Book book)
    {
        Book updatedBook = bookService.updateBook(id, book);

        return ResponseEntity.ok(updatedBook);
    }

    // 6. Delete Book

    @Operation(
        summary = "Delete a book",
        description = "Allows an admin to delete a book that is not associated with existing orders"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Book deleted successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid book ID"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Book not found"),
        @ApiResponse(responseCode = "409", description = "Book associated with existing orders")
    })
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(
            @PathVariable("id") Long id)
    {
        bookService.deleteBook(id);

        return ResponseEntity.noContent().build();
    }

    // 7. Search Books by Title

    @Operation(
        summary = "Search books by title",
        description = "Search books using a partial title with pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Search completed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    })
    @GetMapping("/search/title")
    public ResponseEntity<Page<Book>> searchByTitle(
            @RequestParam("title") String title,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size)
    {
        Page<Book> books = bookService.searchByTitle(
                title, page, size
        );

        return ResponseEntity.ok(books);
    }

    // 8. Search Books by Author

    @Operation(
        summary = "Search books by author",
        description = "Search books using a partial author name with pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Search completed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    })
    @GetMapping("/search/author")
    public ResponseEntity<Page<Book>> searchByAuthor(
            @RequestParam("author") String author,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size)
    {
        Page<Book> books = bookService.searchByAuthor(
                author, page, size
        );

        return ResponseEntity.ok(books);
    }

    // 9. Filter Books by Category

    @Operation(
        summary = "Filter books by category",
        description = "Retrieve books belonging to a specific category with pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Books retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    })
    @GetMapping("/category")
    public ResponseEntity<Page<Book>> filterByCategory(
            @RequestParam("category") String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size)
    {
        Page<Book> books = bookService.filterByCategory(
                category, page, size
        );

        return ResponseEntity.ok(books);
    }
}
