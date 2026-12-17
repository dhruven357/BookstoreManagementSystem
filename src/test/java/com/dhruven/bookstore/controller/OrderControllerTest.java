
package com.dhruven.bookstore.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.dhruven.bookstore.dto.OrderRequest;
import com.dhruven.bookstore.dto.OrderItemRequest;
import com.dhruven.bookstore.dto.OrderResponse;
import com.dhruven.bookstore.dto.OrderItemResponse;

import com.dhruven.bookstore.entity.OrderStatus;

import com.dhruven.bookstore.service.OrderService;

import com.dhruven.bookstore.exception.GlobalExceptionHandler;
import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.InsufficientStockException;
import com.dhruven.bookstore.exception.DuplicateOrderItemException;
import com.dhruven.bookstore.exception.InvalidOrderStatusException;
import com.dhruven.bookstore.exception.InvalidPaginationException;
import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

@ExtendWith(MockitoExtension.class)
public class OrderControllerTest
{
    @Mock
    private OrderService orderService;

    @InjectMocks
    private OrderController orderController;

    private MockMvc mockMvc;

    private ObjectMapper objectMapper;

    private OrderRequest orderRequest;
    private OrderItemRequest itemRequest;
    private OrderResponse orderResponse;

    private Authentication customerAuthentication;
    private Authentication adminAuthentication;

    private final String customerEmail =
            "dhruven@example.com";

    private final String adminEmail =
            "admin@example.com";

    private final Long orderId = 4L;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders
                .standaloneSetup(orderController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();

        // Customer authentication
        customerAuthentication =
                new UsernamePasswordAuthenticationToken(
                        customerEmail,
                        null,
                        List.of()
                );

        // Admin authentication
        adminAuthentication =
                new UsernamePasswordAuthenticationToken(
                        adminEmail,
                        null,
                        List.of()
                );

        // Order item request
        itemRequest = new OrderItemRequest();

        itemRequest.setBookId(2L);
        itemRequest.setQuantity(2);

        // Order request
        orderRequest = new OrderRequest();

        orderRequest.setItems(List.of(itemRequest));

        // Order response
        orderResponse = createOrderResponse(
                OrderStatus.PENDING
        );
    }

    // Helper: Create order response

    private OrderResponse createOrderResponse(
            OrderStatus status)
    {
        OrderItemResponse itemResponse =
                new OrderItemResponse(
                        2L,
                        "Effective Java",
                        2,
                        new BigDecimal("599.00"),
                        new BigDecimal("1198.00")
                );

        return new OrderResponse(
                orderId,
                1L,
                "Dhruven Bhatol",
                new BigDecimal("1198.00"),
                status,
                LocalDateTime.now(),
                List.of(itemResponse)
        );
    }

    // Helper: Create paginated order response

    private Page<OrderResponse> createOrderPage()
    {
        return new PageImpl<>(
                List.of(orderResponse),
                PageRequest.of(0, 10),
                1
        );
    }

    // 1. Test Successful Order Placement

    @Test
    void testPlaceOrderSuccessfully() throws Exception
    {
        when(orderService.placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)))
                .thenReturn(orderResponse);

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.customerName")
                        .value("Dhruven Bhatol"))
                .andExpect(jsonPath("$.totalAmount")
                        .value(1198.00))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.items[0].bookId")
                        .value(2))
                .andExpect(jsonPath("$.items[0].quantity")
                        .value(2));

        verify(orderService).placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)
        );
    }

    // 2. Test Insufficient Stock

    @Test
    void testPlaceOrderInsufficientStock() throws Exception
    {
        when(orderService.placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)))
                .thenThrow(new InsufficientStockException(
                        "Insufficient stock for book: Effective Java"
                ));

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 3. Test Book Not Found

    @Test
    void testPlaceOrderBookNotFound() throws Exception
    {
        itemRequest.setBookId(99999L);

        when(orderService.placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)))
                .thenThrow(new BookNotFoundException(
                        "Book not found with ID: 99999"
                ));

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 4. Test Duplicate Order Items

    @Test
    void testDuplicateOrderItems() throws Exception
    {
        orderRequest.setItems(
                List.of(itemRequest, itemRequest)
        );

        when(orderService.placeOrder(
                any(OrderRequest.class),
                eq(customerEmail)))
                .thenThrow(new DuplicateOrderItemException(
                        "Duplicate book in order"
                ));

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // 5. Test Empty Order Items

    @Test
    void testPlaceOrderWithEmptyItems() throws Exception
    {
        orderRequest.setItems(List.of());

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 6. Test Invalid Quantity

    @Test
    void testPlaceOrderWithInvalidQuantity() throws Exception
    {
        itemRequest.setQuantity(0);

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 7. Test Quantity Greater Than 100

    @Test
    void testPlaceOrderWithExcessiveQuantity() throws Exception
    {
        itemRequest.setQuantity(101);

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 8. Test Missing Book ID

    @Test
    void testPlaceOrderWithMissingBookId() throws Exception
    {
        itemRequest.setBookId(null);

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 9. Test Negative Book ID

    @Test
    void testPlaceOrderWithNegativeBookId() throws Exception
    {
        itemRequest.setBookId(-2L);

        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        orderRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 10. Test Invalid JSON Request

    @Test
    void testPlaceOrderWithInvalidJson() throws Exception
    {
        mockMvc.perform(post("/api/orders")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json}"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 11. Test Get Customer Orders

    @Test
    void testGetCustomerOrders() throws Exception
    {
        when(orderService.getCustomerOrders(
                customerEmail, 0, 10))
                .thenReturn(createOrderPage());

        mockMvc.perform(get("/api/orders/my-orders")
                .principal(customerAuthentication)
                .param("page", "0")
                .param("size", "10"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId")
                        .value(4))
                .andExpect(jsonPath("$.content[0].status")
                        .value("PENDING"));

        verify(orderService).getCustomerOrders(
                customerEmail, 0, 10
        );
    }

    // 12. Test Default Pagination

    @Test
    void testDefaultPagination() throws Exception
    {
        when(orderService.getCustomerOrders(
                customerEmail, 0, 10))
                .thenReturn(createOrderPage());

        mockMvc.perform(get("/api/orders/my-orders")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(orderService).getCustomerOrders(
                customerEmail, 0, 10
        );
    }

    // 13. Test Get Order by ID

    @Test
    void testGetOrderById() throws Exception
    {
        when(orderService.getOrderById(
                orderId, customerEmail))
                .thenReturn(orderResponse);

        mockMvc.perform(get("/api/orders/4")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.totalAmount")
                        .value(1198.00))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        verify(orderService).getOrderById(
                orderId, customerEmail
        );
    }

    // 14. Test Order Not Found

    @Test
    void testGetOrderByIdNotFound() throws Exception
    {
        when(orderService.getOrderById(
                99999L, customerEmail))
                .thenThrow(new OrderNotFoundException(
                        "Order not found with ID: 99999"
                ));

        mockMvc.perform(get("/api/orders/99999")
                .principal(customerAuthentication))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Order not found with ID: 99999"));
    }

    // 15. Test Another Customer's Order

    @Test
    void testCustomerCannotAccessAnotherOrder() throws Exception
    {
        Authentication anotherCustomer =
                new UsernamePasswordAuthenticationToken(
                        "rahul@example.com",
                        null,
                        List.of()
                );

        when(orderService.getOrderById(
                orderId, "rahul@example.com"))
                .thenThrow(new OrderNotFoundException(
                        "Order not found with ID: 4"
                ));

        mockMvc.perform(get("/api/orders/4")
                .principal(anotherCustomer))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 16. Test Get All Orders

    @Test
    void testGetAllOrders() throws Exception
    {
        when(orderService.getAllOrders(null, 0, 10))
                .thenReturn(createOrderPage());

        mockMvc.perform(get("/api/orders")
                .principal(adminAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].orderId")
                        .value(4));

        verify(orderService).getAllOrders(null, 0, 10);
    }

    // 17. Test Filter Orders by Status

    @Test
    void testFilterOrdersByStatus() throws Exception
    {
        orderResponse = createOrderResponse(
                OrderStatus.CONFIRMED
        );

        when(orderService.getAllOrders(
                OrderStatus.CONFIRMED, 0, 10))
                .thenReturn(createOrderPage());

        mockMvc.perform(get("/api/orders")
                .principal(adminAuthentication)
                .param("status", "CONFIRMED"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status")
                        .value("CONFIRMED"));

        verify(orderService).getAllOrders(
                OrderStatus.CONFIRMED, 0, 10
        );
    }

    // 18. Test Invalid Order Status Filter

    @Test
    void testInvalidOrderStatusFilter() throws Exception
    {
        mockMvc.perform(get("/api/orders")
                .principal(adminAuthentication)
                .param("status", "INVALID"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 19. Test Update Order Status to CONFIRMED

    @Test
    void testConfirmOrderSuccessfully() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.CONFIRMED))
                .thenReturn(createOrderResponse(
                        OrderStatus.CONFIRMED
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "CONFIRMED"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));

        verify(orderService).updateOrderStatus(
                orderId, OrderStatus.CONFIRMED
        );
    }

    // 20. Test Update Order Status to SHIPPED

    @Test
    void testShipOrderSuccessfully() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.SHIPPED))
                .thenReturn(createOrderResponse(
                        OrderStatus.SHIPPED
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "SHIPPED"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("SHIPPED"));
    }

    // 21. Test Update Order Status to DELIVERED

    @Test
    void testDeliverOrderSuccessfully() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.DELIVERED))
                .thenReturn(createOrderResponse(
                        OrderStatus.DELIVERED
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "DELIVERED"))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("DELIVERED"));
    }

    // 22. Test Invalid Order Status Transition

    @Test
    void testInvalidOrderStatusTransition() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.DELIVERED))
                .thenThrow(new InvalidOrderStatusException(
                        "Cannot change order status from PENDING to DELIVERED"
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "DELIVERED"))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 23. Test Confirm Order Without Payment

    @Test
    void testConfirmOrderWithoutPayment() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.CONFIRMED))
                .thenThrow(new PaymentNotFoundException(
                        "Payment not found for order: 4"
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "CONFIRMED"))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 24. Test Confirm Order with Failed Payment

    @Test
    void testConfirmOrderWithFailedPayment() throws Exception
    {
        when(orderService.updateOrderStatus(
                orderId, OrderStatus.CONFIRMED))
                .thenThrow(new InvalidPaymentException(
                        "Online payment must be completed"
                ));

        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication)
                .param("status", "CONFIRMED"))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 25. Test Missing Status Parameter

    @Test
    void testMissingOrderStatusParameter() throws Exception
    {
        mockMvc.perform(patch("/api/orders/4/status")
                .principal(adminAuthentication))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }

    // 26. Test Cancel Order Successfully

    @Test
    void testCancelOrderSuccessfully() throws Exception
    {
        when(orderService.cancelOrder(
                orderId, customerEmail))
                .thenReturn(createOrderResponse(
                        OrderStatus.CANCELLED
                ));

        mockMvc.perform(patch("/api/orders/4/cancel")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"));

        verify(orderService).cancelOrder(
                orderId, customerEmail
        );
    }

    // 27. Test Cancel Already Cancelled Order

    @Test
    void testCancelAlreadyCancelledOrder() throws Exception
    {
        when(orderService.cancelOrder(
                orderId, customerEmail))
                .thenThrow(new InvalidOrderStatusException(
                        "Cannot cancel order with status: CANCELLED"
                ));

        mockMvc.perform(patch("/api/orders/4/cancel")
                .principal(customerAuthentication))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 28. Test Cannot Cancel Shipped Order

    @Test
    void testCannotCancelShippedOrder() throws Exception
    {
        when(orderService.cancelOrder(
                orderId, customerEmail))
                .thenThrow(new InvalidOrderStatusException(
                        "Cannot cancel order with status: SHIPPED"
                ));

        mockMvc.perform(patch("/api/orders/4/cancel")
                .principal(customerAuthentication))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 29. Test Invalid Pagination

    @Test
    void testInvalidPagination() throws Exception
    {
        when(orderService.getCustomerOrders(
                customerEmail, -1, 10))
                .thenThrow(new InvalidPaginationException(
                        "Page number cannot be negative"
                ));

        mockMvc.perform(get("/api/orders/my-orders")
                .principal(customerAuthentication)
                .param("page", "-1")
                .param("size", "10"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // 30. Test Invalid Order ID Type

    @Test
    void testInvalidOrderIdType() throws Exception
    {
        mockMvc.perform(get("/api/orders/abc")
                .principal(customerAuthentication))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(orderService);
    }
}
