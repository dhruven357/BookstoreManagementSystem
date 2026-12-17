
package com.dhruven.bookstore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.service.BookService;

import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.DuplicateIsbnException;
import com.dhruven.bookstore.exception.BookInUseException;
import com.dhruven.bookstore.exception.InvalidPaginationException;
import com.dhruven.bookstore.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
public class BookControllerTest
{
    @Mock
    private BookService bookService;

    @InjectMocks
    private BookController bookController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private Book book;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders
                .standaloneSetup(bookController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();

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

    // Helper method for paginated book data

    private Page<Book> createBookPage()
    {
        return new PageImpl<>(
                List.of(book),
                PageRequest.of(0, 10),
                1
        );
    }

    // 1. Test Add Book Successfully

    @Test
    void testAddBookSuccessfully() throws Exception
    {
        when(bookService.addBook(any(Book.class)))
                .thenReturn(book);

        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.title").value("Effective Java"))
                .andExpect(jsonPath("$.author").value("Joshua Bloch"))
                .andExpect(jsonPath("$.price").value(599.00))
                .andExpect(jsonPath("$.stock").value(10));

        verify(bookService).addBook(any(Book.class));
    }

    // 2. Test Duplicate ISBN

    @Test
    void testAddBookDuplicateIsbn() throws Exception
    {
        when(bookService.addBook(any(Book.class)))
                .thenThrow(new DuplicateIsbnException(
                        "ISBN already exists!"
                ));

        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("ISBN already exists!"));
    }

    // 3. Test Get All Books

    @Test
    void testGetAllBooks() throws Exception
    {
        when(bookService.getAllBooks(0, 10))
                .thenReturn(createBookPage());

        mockMvc.perform(get("/api/books")
                .param("page", "0")
                .param("size", "10"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Effective Java"));

        verify(bookService).getAllBooks(0, 10);
    }

    // 4. Test Default Pagination

    @Test
    void testDefaultPagination() throws Exception
    {
        when(bookService.getAllBooks(0, 10))
                .thenReturn(createBookPage());

        mockMvc.perform(get("/api/books"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(bookService).getAllBooks(0, 10);
    }

    // 5. Test Get Book by ID

    @Test
    void testGetBookById() throws Exception
    {
        when(bookService.getBookById(2L))
                .thenReturn(book);

        mockMvc.perform(get("/api/books/2"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.title")
                        .value("Effective Java"))
                .andExpect(jsonPath("$.isbn")
                        .value("9780134685991"));
    }

    // 6. Test Book Not Found

    @Test
    void testGetBookByIdNotFound() throws Exception
    {
        when(bookService.getBookById(99999L))
                .thenThrow(new BookNotFoundException(
                        "Book not found with ID: 99999"
                ));

        mockMvc.perform(get("/api/books/99999"))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Book not found with ID: 99999"));
    }

    // 7. Test Get Book by ISBN

    @Test
    void testGetBookByIsbn() throws Exception
    {
        when(bookService.getBookByIsbn("9780134685991"))
                .thenReturn(book);

        mockMvc.perform(
                get("/api/books/isbn/9780134685991"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn")
                        .value("9780134685991"))
                .andExpect(jsonPath("$.title")
                        .value("Effective Java"));
    }

    // 8. Test Update Book

    @Test
    void testUpdateBook() throws Exception
    {
        book.setTitle("Effective Java - Updated");
        book.setPrice(new BigDecimal("699.00"));
        book.setStock(20);

        when(bookService.updateBook(eq(2L), any(Book.class)))
                .thenReturn(book);

        mockMvc.perform(put("/api/books/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title")
                        .value("Effective Java - Updated"))
                .andExpect(jsonPath("$.price").value(699.00))
                .andExpect(jsonPath("$.stock").value(20));

        verify(bookService)
                .updateBook(eq(2L), any(Book.class));
    }

    // 9. Test Delete Book

    @Test
    void testDeleteBook() throws Exception
    {
        doNothing().when(bookService).deleteBook(2L);

        mockMvc.perform(delete("/api/books/2"))

                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookService).deleteBook(2L);
    }

    // 10. Test Delete Book Associated with Orders

    @Test
    void testDeleteBookInUse() throws Exception
    {
        doThrow(new BookInUseException(
                "Cannot delete book because it is associated with existing orders"
        )).when(bookService).deleteBook(2L);

        mockMvc.perform(delete("/api/books/2"))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 11. Test Search Books by Title

    @Test
    void testSearchByTitle() throws Exception
    {
        when(bookService.searchByTitle("effective", 0, 10))
                .thenReturn(createBookPage());

        mockMvc.perform(get("/api/books/search/title")
                .param("title", "effective"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Effective Java"));

        verify(bookService)
                .searchByTitle("effective", 0, 10);
    }

    // 12. Test Search Books by Author

    @Test
    void testSearchByAuthor() throws Exception
    {
        when(bookService.searchByAuthor("joshua", 0, 10))
                .thenReturn(createBookPage());

        mockMvc.perform(get("/api/books/search/author")
                .param("author", "joshua"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].author")
                        .value("Joshua Bloch"));

        verify(bookService)
                .searchByAuthor("joshua", 0, 10);
    }

    // 13. Test Filter Books by Category

    @Test
    void testFilterByCategory() throws Exception
    {
        when(bookService.filterByCategory(
                "Programming", 0, 10))
                .thenReturn(createBookPage());

        mockMvc.perform(get("/api/books/category")
                .param("category", "Programming"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].category")
                        .value("Programming"));

        verify(bookService)
                .filterByCategory("Programming", 0, 10);
    }

    // 14. Test Blank Book Title

    @Test
    void testAddBookWithBlankTitle() throws Exception
    {
        book.setTitle("");

        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    // 15. Test Invalid Book Price

    @Test
    void testAddBookWithInvalidPrice() throws Exception
    {
        book.setPrice(new BigDecimal("-100.00"));

        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    // 16. Test Negative Book Stock

    @Test
    void testAddBookWithNegativeStock() throws Exception
    {
        book.setStock(-5);

        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(book)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    // 17. Test Invalid Pagination

    @Test
    void testInvalidPagination() throws Exception
    {
        when(bookService.getAllBooks(-1, 10))
                .thenThrow(new InvalidPaginationException(
                        "Page number cannot be negative"
                ));

        mockMvc.perform(get("/api/books")
                .param("page", "-1")
                .param("size", "10"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Page number cannot be negative"));
    }

    // 18. Test Invalid Book ID Type

    @Test
    void testInvalidBookIdType() throws Exception
    {
        mockMvc.perform(get("/api/books/abc"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    // 19. Test Missing Search Parameter

    @Test
    void testMissingSearchParameter() throws Exception
    {
        mockMvc.perform(get("/api/books/search/title"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }

    // 20. Test Invalid JSON Request

    @Test
    void testInvalidJsonRequest() throws Exception
    {
        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json}"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookService);
    }
}
