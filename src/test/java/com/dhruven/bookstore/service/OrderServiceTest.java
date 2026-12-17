
package com.dhruven.bookstore.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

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

import com.dhruven.bookstore.dto.OrderRequest;
import com.dhruven.bookstore.dto.OrderItemRequest;
import com.dhruven.bookstore.dto.OrderResponse;

import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.Order;
import com.dhruven.bookstore.entity.OrderItem;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.entity.Payment;
import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.exception.InsufficientStockException;
import com.dhruven.bookstore.exception.DuplicateOrderItemException;
import com.dhruven.bookstore.exception.InvalidOrderStatusException;
import com.dhruven.bookstore.exception.InvalidPaginationException;
import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

import com.dhruven.bookstore.repository.BookRepository;
import com.dhruven.bookstore.repository.UserRepository;
import com.dhruven.bookstore.repository.OrderRepository;
import com.dhruven.bookstore.repository.OrderItemRepository;
import com.dhruven.bookstore.repository.PaymentRepository;
import java.util.ArrayList;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest
{
    @Mock
    private BookRepository bookRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private OrderService orderService;

    private User user;
    private Book book;
    private Order order;
    private OrderItem orderItem;
    private OrderRequest request;
    private Payment payment;

    private final String email = "dhruven@example.com";
    private final Long bookId = 2L;
    private final Long orderId = 1L;

    @BeforeEach
    void setUp()
    {
        // Customer data
        user = new User();

        user.setId(1L);
        user.setName("Dhruven Bhatol");
        user.setEmail(email);
        user.setRole(Role.CUSTOMER);

        // Book data
        book = new Book();

        book.setId(bookId);
        book.setTitle("Effective Java");
        book.setAuthor("Joshua Bloch");
        book.setIsbn("9780134685991");
        book.setCategory("Programming");
        book.setPrice(new BigDecimal("599.00"));
        book.setStock(10);

        // Order data
        order = spy(new Order());

        lenient().when(order.getId())
                .thenReturn(orderId);

        order.setUser(user);
        order.setTotalAmount(new BigDecimal("1198.00"));
        order.setStatus(OrderStatus.PENDING);

        // Order item data
        orderItem = new OrderItem();

        orderItem.setOrder(order);
        orderItem.setBook(book);
        orderItem.setQuantity(2);
        orderItem.setUnitPrice(new BigDecimal("599.00"));
        orderItem.setSubtotal(new BigDecimal("1198.00"));

        // Order request
        OrderItemRequest itemRequest = new OrderItemRequest();

        itemRequest.setBookId(bookId);
        itemRequest.setQuantity(2);

        request = new OrderRequest();

        request.setItems(List.of(itemRequest));

        // Payment data
        payment = new Payment();

        payment.setOrder(order);
        payment.setAmount(new BigDecimal("1198.00"));
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
    }

    // Helper method for order response

    private void mockOrderItems()
    {
        when(orderItemRepository.findByOrderId(orderId))
                .thenAnswer(invocation ->
                        new ArrayList<>(List.of(orderItem)));
    }

    // 1. Test Successful Order Placement

    @Test
    void testPlaceOrderSuccessfully()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> {

                    Order savedOrder = invocation.getArgument(0);

                    Order persistedOrder = spy(savedOrder);

                    when(persistedOrder.getId())
                            .thenReturn(orderId);

                    return persistedOrder;
                });

        when(orderItemRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockOrderItems();

        // Act
        OrderResponse response =
                orderService.placeOrder(request, email);

        // Assert
        assertNotNull(response);
        assertEquals(orderId, response.getOrderId());
        assertEquals(1L, response.getUserId());
        assertEquals(OrderStatus.PENDING, response.getStatus());

        assertEquals(
                new BigDecimal("1198.00"),
                response.getTotalAmount()
        );

        assertEquals(1, response.getItems().size());
        assertEquals(2, response.getItems().get(0).getQuantity());

        // Stock deduction
        assertEquals(8, book.getStock());

        verify(bookRepository).save(book);
        verify(orderRepository).save(any(Order.class));
        verify(orderItemRepository).saveAll(anyList());
    }

    // 2. Test Insufficient Stock

    @Test
    void testPlaceOrderInsufficientStock()
    {
        book.setStock(1);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        assertThrows(
                InsufficientStockException.class,
                () -> orderService.placeOrder(request, email)
        );

        assertEquals(1, book.getStock());

        verify(bookRepository, never())
                .save(any(Book.class));

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    // 3. Test Book Not Found

    @Test
    void testPlaceOrderBookNotFound()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.empty());

        assertThrows(
                BookNotFoundException.class,
                () -> orderService.placeOrder(request, email)
        );

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    // 4. Test Duplicate Order Items

    @Test
    void testDuplicateOrderItems()
    {
        OrderItemRequest firstItem = new OrderItemRequest();

        firstItem.setBookId(bookId);
        firstItem.setQuantity(2);

        OrderItemRequest secondItem = new OrderItemRequest();

        secondItem.setBookId(bookId);
        secondItem.setQuantity(1);

        request.setItems(List.of(firstItem, secondItem));

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        lenient().when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        assertThrows(
                DuplicateOrderItemException.class,
                () -> orderService.placeOrder(request, email)
        );

        verify(orderRepository, never())
                .save(any(Order.class));

        verify(orderItemRepository, never())
                .saveAll(anyList());
    }

    // 5. Test Get Order by ID

    @Test
    void testGetOrderById()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        mockOrderItems();

        OrderResponse response =
                orderService.getOrderById(orderId, email);

        assertNotNull(response);
        assertEquals(orderId, response.getOrderId());
        assertEquals(OrderStatus.PENDING, response.getStatus());

        assertEquals(
                new BigDecimal("1198.00"),
                response.getTotalAmount()
        );
    }

    // 6. Test Order Not Found

    @Test
    void testGetOrderByIdNotFound()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.getOrderById(orderId, email)
        );

        verifyNoInteractions(orderItemRepository);
    }

    // 7. Test Unauthorized Order Access

    @Test
    void testCustomerCannotAccessAnotherCustomerOrder()
    {
        User anotherCustomer = new User();

        anotherCustomer.setId(99L);
        anotherCustomer.setEmail("rahul@example.com");
        anotherCustomer.setRole(Role.CUSTOMER);

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(anotherCustomer));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                OrderNotFoundException.class,
                () -> orderService.getOrderById(
                        orderId, "rahul@example.com"
                )
        );

        verifyNoInteractions(orderItemRepository);
    }

    // 8. Test Admin Can Access Customer Order

    @Test
    void testAdminCanAccessCustomerOrder()
    {
        User admin = new User();

        admin.setId(3L);
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        mockOrderItems();

        OrderResponse response =
                orderService.getOrderById(
                        orderId, "admin@example.com"
                );

        assertNotNull(response);
        assertEquals(orderId, response.getOrderId());
        assertEquals(user.getId(), response.getUserId());
    }

    // 9. Test Get Customer Orders

    @Test
    void testGetCustomerOrders()
    {
        Pageable pageable = PageRequest.of(
                0, 10,
                Sort.by("orderDate").descending()
                        .and(Sort.by("id").descending())
        );

        Page<Order> orderPage =
                new PageImpl<>(List.of(order), pageable, 1);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByUserId(
                user.getId(), pageable))
                .thenReturn(orderPage);

        mockOrderItems();

        Page<OrderResponse> response =
                orderService.getCustomerOrders(email, 0, 10);

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());
        assertEquals(orderId,
                response.getContent().get(0).getOrderId());

        verify(orderRepository)
                .findByUserId(user.getId(), pageable);
    }

    // 10. Test Get All Orders

    @Test
    void testGetAllOrders()
    {
        Pageable pageable = PageRequest.of(
                0, 10,
                Sort.by("orderDate").descending()
                        .and(Sort.by("id").descending())
        );

        Page<Order> orderPage =
                new PageImpl<>(List.of(order), pageable, 1);

        when(orderRepository.findAll(pageable))
                .thenReturn(orderPage);

        mockOrderItems();

        Page<OrderResponse> response =
                orderService.getAllOrders(null, 0, 10);

        assertNotNull(response);
        assertEquals(1, response.getTotalElements());

        verify(orderRepository).findAll(pageable);
    }

    // 11. Test Filter Orders by Status

    @Test
    void testFilterOrdersByStatus()
    {
        order.setStatus(OrderStatus.CONFIRMED);

        Pageable pageable = PageRequest.of(
                0, 10,
                Sort.by("orderDate").descending()
                        .and(Sort.by("id").descending())
        );

        Page<Order> orderPage =
                new PageImpl<>(List.of(order), pageable, 1);

        when(orderRepository.findByStatus(
                OrderStatus.CONFIRMED, pageable))
                .thenReturn(orderPage);

        mockOrderItems();

        Page<OrderResponse> response =
                orderService.getAllOrders(
                        OrderStatus.CONFIRMED, 0, 10
                );

        assertEquals(1, response.getTotalElements());

        assertEquals(
                OrderStatus.CONFIRMED,
                response.getContent().get(0).getStatus()
        );
    }

    // 12. Test Confirm Paid Order

    @Test
    void testConfirmOrderSuccessfully()
    {
        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId, OrderStatus.CONFIRMED
                );

        assertEquals(
                OrderStatus.CONFIRMED,
                response.getStatus()
        );

        verify(orderRepository).save(order);
    }

    // 13. Test Invalid Order Status Transition

    @Test
    void testInvalidOrderStatusTransition()
    {
        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderStatusException.class,
                () -> orderService.updateOrderStatus(
                        orderId, OrderStatus.DELIVERED
                )
        );

        assertEquals(OrderStatus.PENDING, order.getStatus());

        verify(orderRepository, never())
                .save(any(Order.class));

        verifyNoInteractions(paymentRepository);
    }

    // 14. Test Confirm Order Without Payment

    @Test
    void testConfirmOrderWithoutPayment()
    {
        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                PaymentNotFoundException.class,
                () -> orderService.updateOrderStatus(
                        orderId, OrderStatus.CONFIRMED
                )
        );

        assertEquals(OrderStatus.PENDING, order.getStatus());

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    // 15. Test Confirm Order with Failed Payment

    @Test
    void testConfirmOrderWithFailedPayment()
    {
        payment.setPaymentStatus(PaymentStatus.FAILED);

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        assertThrows(
                InvalidPaymentException.class,
                () -> orderService.updateOrderStatus(
                        orderId, OrderStatus.CONFIRMED
                )
        );

        assertEquals(OrderStatus.PENDING, order.getStatus());

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    // 16. Test Ship Confirmed Order

    @Test
    void testShipOrderSuccessfully()
    {
        order.setStatus(OrderStatus.CONFIRMED);

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId, OrderStatus.SHIPPED
                );

        assertEquals(OrderStatus.SHIPPED, response.getStatus());
    }

    // 17. Test Deliver Shipped Order

    @Test
    void testDeliverOrderSuccessfully()
    {
        order.setStatus(OrderStatus.SHIPPED);

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId, OrderStatus.DELIVERED
                );

        assertEquals(OrderStatus.DELIVERED, response.getStatus());
    }

    // 18. Test COD Payment Completion on Delivery

    @Test
    void testCashOnDeliveryPaymentCompletion()
    {
        order.setStatus(OrderStatus.SHIPPED);

        payment.setPaymentMethod(
                PaymentMethod.CASH_ON_DELIVERY
        );

        payment.setPaymentStatus(PaymentStatus.PENDING);

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId, OrderStatus.DELIVERED
                );

        assertEquals(OrderStatus.DELIVERED, response.getStatus());

        assertEquals(
                PaymentStatus.SUCCESS,
                payment.getPaymentStatus()
        );

        verify(paymentRepository).save(payment);
    }

    // 19. Test Cancel Order and Restore Stock

    @Test
    void testCancelOrderSuccessfully()
    {
        book.setStock(8);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.cancelOrder(orderId, email);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());

        // Stock restored from 8 to 10
        assertEquals(10, book.getStock());

        verify(bookRepository).save(book);
        verify(orderRepository).save(order);
    }

    // 20. Test Refund Payment on Cancellation

    @Test
    void testCancelOrderWithPaymentRefund()
    {
        order.setStatus(OrderStatus.CONFIRMED);

        book.setStock(8);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.cancelOrder(orderId, email);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());

        assertEquals(
                PaymentStatus.REFUNDED,
                payment.getPaymentStatus()
        );

        assertEquals(10, book.getStock());

        verify(paymentRepository).save(payment);
        verify(bookRepository).save(book);
    }

    // 21. Test Cancel COD Payment

    @Test
    void testCancelCashOnDeliveryOrder()
    {
        book.setStock(8);

        payment.setPaymentMethod(
                PaymentMethod.CASH_ON_DELIVERY
        );

        payment.setPaymentStatus(PaymentStatus.PENDING);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        when(bookRepository.findByIdForUpdate(bookId))
                .thenReturn(Optional.of(book));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(orderRepository.save(order))
                .thenReturn(order);

        mockOrderItems();

        OrderResponse response =
                orderService.cancelOrder(orderId, email);

        assertEquals(OrderStatus.CANCELLED, response.getStatus());

        assertEquals(
                PaymentStatus.CANCELLED,
                payment.getPaymentStatus()
        );

        assertEquals(10, book.getStock());

        verify(paymentRepository).save(payment);
    }

    // 22. Test Already Cancelled Order

    @Test
    void testCancelAlreadyCancelledOrder()
    {
        order.setStatus(OrderStatus.CANCELLED);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderStatusException.class,
                () -> orderService.cancelOrder(orderId, email)
        );

        verifyNoInteractions(
                bookRepository,
                orderItemRepository,
                paymentRepository
        );

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    // 23. Test Cannot Cancel Shipped Order

    @Test
    void testCannotCancelShippedOrder()
    {
        order.setStatus(OrderStatus.SHIPPED);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderStatusException.class,
                () -> orderService.cancelOrder(orderId, email)
        );

        assertEquals(OrderStatus.SHIPPED, order.getStatus());

        verifyNoInteractions(
                bookRepository,
                orderItemRepository,
                paymentRepository
        );
    }

    // 24. Test Invalid Pagination

    @Test
    void testInvalidPagination()
    {
        assertThrows(
                InvalidPaginationException.class,
                () -> orderService.getAllOrders(null, -1, 10)
        );

        assertThrows(
                InvalidPaginationException.class,
                () -> orderService.getAllOrders(null, 0, 0)
        );

        assertThrows(
                InvalidPaginationException.class,
                () -> orderService.getAllOrders(null, 0, 101)
        );

        assertThrows(
                InvalidPaginationException.class,
                () -> orderService.getCustomerOrders(email, -1, 10)
        );

        verifyNoInteractions(
                userRepository,
                orderRepository
        );
    }
}
