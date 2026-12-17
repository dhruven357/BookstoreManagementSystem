
package com.dhruven.bookstore.security;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;

import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.util.ReflectionTestUtils;

import com.dhruven.bookstore.config.SecurityConfig;
import com.dhruven.bookstore.config.PasswordConfig;

import com.dhruven.bookstore.controller.BookController;
import com.dhruven.bookstore.controller.UserController;
import com.dhruven.bookstore.controller.OrderController;
import com.dhruven.bookstore.controller.PaymentController;

import com.dhruven.bookstore.service.BookService;
import com.dhruven.bookstore.service.UserService;
import com.dhruven.bookstore.service.AuthService;
import com.dhruven.bookstore.service.OrderService;
import com.dhruven.bookstore.service.PaymentService;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

import com.dhruven.bookstore.dto.RegisterRequest;
import com.dhruven.bookstore.dto.UserResponse;
import com.dhruven.bookstore.dto.LoginRequest;
import com.dhruven.bookstore.dto.LoginResponse;
import com.dhruven.bookstore.dto.OrderRequest;
import com.dhruven.bookstore.dto.OrderResponse;
import com.dhruven.bookstore.dto.PaymentRequest;
import com.dhruven.bookstore.dto.PaymentResponse;

@WebMvcTest(controllers = {
        BookController.class,
        UserController.class,
        OrderController.class,
        PaymentController.class
})
@Import({
        SecurityConfig.class,
        PasswordConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class
})
@TestPropertySource(properties = {
        "jwt.secret=Ym9va3N0b3JlLXRlc3Qtc2VjcmV0LWtleS0xMjM0NTY3ODkw",
        "jwt.expiration=3600000"
})
public class SecurityConfigTest
{
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private BookService bookService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private OrderService orderService;

    @MockitoBean
    private PaymentService paymentService;

    private UserDetails customerDetails;
    private UserDetails adminDetails;

    private Book book;

    private final String customerEmail =
            "dhruven@example.com";

    private final String adminEmail =
            "admin@example.com";

    private final String bookJson = """
            {
                "title": "Effective Java",
                "author": "Joshua Bloch",
                "isbn": "9780134685991",
                "category": "Programming",
                "description": "Java programming best practices",
                "price": 599.00,
                "stock": 10
            }
            """;

    private final String orderJson = """
            {
                "items": [
                    {
                        "bookId": 2,
                        "quantity": 2
                    }
                ]
            }
            """;

    private final String paymentJson = """
            {
                "orderId": 4,
                "paymentMethod": "UPI",
                "simulateFailure": false
            }
            """;

    @BeforeEach
    void setUp()
    {
        customerDetails = User
                .withUsername(customerEmail)
                .password("mock-password")
                .roles("CUSTOMER")
                .build();

        adminDetails = User
                .withUsername(adminEmail)
                .password("mock-password")
                .roles("ADMIN")
                .build();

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

    // Helper: Create order response

    private OrderResponse createOrderResponse(
            OrderStatus status)
    {
        return new OrderResponse(
                4L,
                1L,
                "Dhruven Bhatol",
                new BigDecimal("1198.00"),
                status,
                LocalDateTime.now(),
                List.of()
        );
    }

    // Helper: Create payment response

    private PaymentResponse createPaymentResponse()
    {
        return new PaymentResponse(
                1L,
                4L,
                new BigDecimal("1198.00"),
                PaymentMethod.UPI,
                PaymentStatus.SUCCESS,
                "TXN-TEST-12345",
                LocalDateTime.now()
        );
    }

    // ==========================================
    // PUBLIC ENDPOINT TESTING
    // ==========================================

    // 1. Public access to all books

    @Test
    void testPublicAccessToBooks() throws Exception
    {
        when(bookService.getAllBooks(0, 10))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isOk());
    }

    // 2. Public access to book by ID

    @Test
    void testPublicAccessToBookById() throws Exception
    {
        when(bookService.getBookById(2L))
                .thenReturn(book);

        mockMvc.perform(get("/api/books/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

    // 3. Public registration

    @Test
    void testPublicRegistration() throws Exception
    {
        when(userService.registerUser(
                any(RegisterRequest.class)))
                .thenReturn(new UserResponse(
                        1L,
                        "Dhruven Bhatol",
                        customerEmail,
                        Role.CUSTOMER
                ));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Dhruven Bhatol",
                            "email": "dhruven@example.com",
                            "password": "TestPassword123"
                        }
                        """))
                .andExpect(status().isCreated());
    }

    // 4. Public login

    @Test
    void testPublicLogin() throws Exception
    {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new LoginResponse(
                        "mock-jwt-token",
                        1L,
                        "Dhruven Bhatol",
                        customerEmail,
                        Role.CUSTOMER
                ));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "dhruven@example.com",
                            "password": "TestPassword123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    // ==========================================
    // UNAUTHENTICATED ACCESS - HTTP 401
    // ==========================================

    // 5. Add book without authentication

    @Test
    void testAddBookWithoutAuthentication() throws Exception
    {
        mockMvc.perform(post("/api/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookService);
    }

    // 6. Place order without authentication

    @Test
    void testPlaceOrderWithoutAuthentication() throws Exception
    {
        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 7. Get all orders without authentication

    @Test
    void testGetOrdersWithoutAuthentication() throws Exception
    {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 8. Payment without authentication

    @Test
    void testPaymentWithoutAuthentication() throws Exception
    {
        mockMvc.perform(post("/api/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentJson))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(paymentService);
    }

    // ==========================================
    // CUSTOMER AUTHORIZATION
    // ==========================================

    // 9. Customer cannot add book

    @Test
    void testCustomerCannotAddBook() throws Exception
    {
        mockMvc.perform(post("/api/books")
                .with(user(customerDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson))
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookService);
    }

    // 10. Customer cannot update book

    @Test
    void testCustomerCannotUpdateBook() throws Exception
    {
        mockMvc.perform(put("/api/books/2")
                .with(user(customerDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson))
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookService);
    }

    // 11. Customer cannot delete book

    @Test
    void testCustomerCannotDeleteBook() throws Exception
    {
        mockMvc.perform(delete("/api/books/2")
                .with(user(customerDetails)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookService);
    }

    // 12. Customer can place order

    @Test
    void testCustomerCanPlaceOrder() throws Exception
    {
        when(orderService.placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)))
                .thenReturn(createOrderResponse(
                        OrderStatus.PENDING
                ));

        mockMvc.perform(post("/api/orders")
                .with(user(customerDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson))
                .andExpect(status().isCreated());

        verify(orderService).placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)
        );
    }

    // 13. Customer can view own orders

    @Test
    void testCustomerCanViewOwnOrders() throws Exception
    {
        when(orderService.getCustomerOrders(
                customerEmail, 0, 10))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders/my-orders")
                .with(user(customerDetails)))
                .andExpect(status().isOk());
    }

    // 14. Customer cannot view all orders

    @Test
    void testCustomerCannotViewAllOrders() throws Exception
    {
        mockMvc.perform(get("/api/orders")
                .with(user(customerDetails)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    // 15. Customer cannot update order status

    @Test
    void testCustomerCannotUpdateOrderStatus() throws Exception
    {
        mockMvc.perform(patch("/api/orders/4/status")
                .with(user(customerDetails))
                .param("status", "CONFIRMED"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    // 16. Customer can cancel order

    @Test
    void testCustomerCanCancelOrder() throws Exception
    {
        when(orderService.cancelOrder(4L, customerEmail))
                .thenReturn(createOrderResponse(
                        OrderStatus.CANCELLED
                ));

        mockMvc.perform(patch("/api/orders/4/cancel")
                .with(user(customerDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));
    }

    // 17. Customer can process payment

    @Test
    void testCustomerCanProcessPayment() throws Exception
    {
        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse());

        mockMvc.perform(post("/api/payments")
                .with(user(customerDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentJson))
                .andExpect(status().isOk());
    }

    // 18. Customer can view payment

    @Test
    void testCustomerCanViewPayment() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                4L, customerEmail))
                .thenReturn(createPaymentResponse());

        mockMvc.perform(get("/api/payments/order/4")
                .with(user(customerDetails)))
                .andExpect(status().isOk());
    }

    // ==========================================
    // ADMIN AUTHORIZATION
    // ==========================================

    // 19. Admin can add book

    @Test
    void testAdminCanAddBook() throws Exception
    {
        when(bookService.addBook(any(Book.class)))
                .thenReturn(book);

        mockMvc.perform(post("/api/books")
                .with(user(adminDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson))
                .andExpect(status().isCreated());
    }

    // 20. Admin can update book

    @Test
    void testAdminCanUpdateBook() throws Exception
    {
        when(bookService.updateBook(
                eq(2L), any(Book.class)))
                .thenReturn(book);

        mockMvc.perform(put("/api/books/2")
                .with(user(adminDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson))
                .andExpect(status().isOk());
    }

    // 21. Admin can delete book

    @Test
    void testAdminCanDeleteBook() throws Exception
    {
        mockMvc.perform(delete("/api/books/2")
                .with(user(adminDetails)))
                .andExpect(status().isNoContent());

        verify(bookService).deleteBook(2L);
    }

    // 22. Admin can view all orders

    @Test
    void testAdminCanViewAllOrders() throws Exception
    {
        when(orderService.getAllOrders(null, 0, 10))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders")
                .with(user(adminDetails)))
                .andExpect(status().isOk());
    }

    // 23. Admin can update order status

    @Test
    void testAdminCanUpdateOrderStatus() throws Exception
    {
        when(orderService.updateOrderStatus(
                4L, OrderStatus.CONFIRMED))
                .thenReturn(createOrderResponse(
                        OrderStatus.CONFIRMED
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .with(user(adminDetails))
                .param("status", "CONFIRMED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));
    }

    // 24. Admin cannot place customer order

    @Test
    void testAdminCannotPlaceOrder() throws Exception
    {
        mockMvc.perform(post("/api/orders")
                .with(user(adminDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(orderJson))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    // 25. Admin cannot process customer payment

    @Test
    void testAdminCannotProcessPayment() throws Exception
    {
        mockMvc.perform(post("/api/payments")
                .with(user(adminDetails))
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentJson))
                .andExpect(status().isForbidden());

        verifyNoInteractions(paymentService);
    }

    // 26. Admin can view customer payment

    @Test
    void testAdminCanViewPayment() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                4L, adminEmail))
                .thenReturn(createPaymentResponse());

        mockMvc.perform(get("/api/payments/order/4")
                .with(user(adminDetails)))
                .andExpect(status().isOk());
    }

    // 27. Admin can cancel order

    @Test
    void testAdminCanCancelOrder() throws Exception
    {
        when(orderService.cancelOrder(4L, adminEmail))
                .thenReturn(createOrderResponse(
                        OrderStatus.CANCELLED
                ));

        mockMvc.perform(patch("/api/orders/4/cancel")
                .with(user(adminDetails)))
                .andExpect(status().isOk());
    }

    // ==========================================
    // REAL JWT AUTHENTICATION TESTING
    // ==========================================

    // 28. Valid customer JWT

    @Test
    void testValidCustomerJwt() throws Exception
    {
        String token =
                jwtService.generateToken(customerEmail);

        when(customUserDetailsService
                .loadUserByUsername(customerEmail))
                .thenReturn(customerDetails);

        when(orderService.getCustomerOrders(
                customerEmail, 0, 10))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders/my-orders")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(orderService).getCustomerOrders(
                customerEmail, 0, 10
        );
    }

    // 29. Valid admin JWT

    @Test
    void testValidAdminJwt() throws Exception
    {
        String token =
                jwtService.generateToken(adminEmail);

        when(customUserDetailsService
                .loadUserByUsername(adminEmail))
                .thenReturn(adminDetails);

        when(orderService.getAllOrders(null, 0, 10))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/orders")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    // 30. Customer JWT accessing admin endpoint

    @Test
    void testCustomerJwtAccessDenied() throws Exception
    {
        String token =
                jwtService.generateToken(customerEmail);

        when(customUserDetailsService
                .loadUserByUsername(customerEmail))
                .thenReturn(customerDetails);

        mockMvc.perform(get("/api/orders")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        verifyNoInteractions(orderService);
    }

    // 31. Invalid JWT

    @Test
    void testInvalidJwt() throws Exception
    {
        mockMvc.perform(get("/api/orders")
                .header("Authorization",
                        "Bearer invalid-jwt-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 32. Expired JWT

    @Test
    void testExpiredJwt() throws Exception
    {
        JwtService expiredJwtService = new JwtService();

        String testSecret = Base64.getEncoder()
                .encodeToString(
                        "bookstore-test-secret-key-1234567890"
                                .getBytes(StandardCharsets.UTF_8)
                );

        ReflectionTestUtils.setField(
                expiredJwtService,
                "secretKey",
                testSecret
        );

        ReflectionTestUtils.setField(
                expiredJwtService,
                "expiration",
                -60000L
        );

        String expiredToken =
                expiredJwtService.generateToken(customerEmail);

        mockMvc.perform(get("/api/orders/my-orders")
                .header("Authorization",
                        "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 33. JWT with invalid signature

    @Test
    void testJwtWithInvalidSignature() throws Exception
    {
        JwtService anotherJwtService = new JwtService();

        String differentSecret = Base64.getEncoder()
                .encodeToString(
                        "different-test-secret-key-9876543210"
                                .getBytes(StandardCharsets.UTF_8)
                );

        ReflectionTestUtils.setField(
                anotherJwtService,
                "secretKey",
                differentSecret
        );

        ReflectionTestUtils.setField(
                anotherJwtService,
                "expiration",
                3600000L
        );

        String token =
                anotherJwtService.generateToken(adminEmail);

        mockMvc.perform(get("/api/orders")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 34. JWT belonging to nonexistent user

    @Test
    void testJwtWithUnknownUser() throws Exception
    {
        String unknownEmail = "unknown@example.com";

        String token =
                jwtService.generateToken(unknownEmail);

        when(customUserDetailsService
                .loadUserByUsername(unknownEmail))
                .thenThrow(new UsernameNotFoundException(
                        "User not found"
                ));

        mockMvc.perform(get("/api/orders")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }

    // 35. Authorization header without Bearer prefix

    @Test
    void testJwtWithoutBearerPrefix() throws Exception
    {
        String token =
                jwtService.generateToken(adminEmail);

        mockMvc.perform(get("/api/orders")
                .header("Authorization", token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(orderService);
    }
}
