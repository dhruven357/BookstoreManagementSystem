package com.dhruven.bookstore.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dhruven.bookstore.dto.OrderItemRequest;
import com.dhruven.bookstore.dto.OrderItemResponse;
import com.dhruven.bookstore.dto.OrderRequest;
import com.dhruven.bookstore.dto.OrderResponse;
import com.dhruven.bookstore.entity.Book;
import com.dhruven.bookstore.entity.Order;
import com.dhruven.bookstore.entity.OrderItem;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.exception.BookNotFoundException;
import com.dhruven.bookstore.exception.DuplicateOrderItemException;
import com.dhruven.bookstore.exception.InsufficientStockException;
import com.dhruven.bookstore.exception.InvalidOrderStatusException;
import com.dhruven.bookstore.exception.InvalidPaginationException;
import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.repository.BookRepository;
import com.dhruven.bookstore.repository.OrderItemRepository;
import com.dhruven.bookstore.repository.OrderRepository;
import com.dhruven.bookstore.repository.UserRepository;
import com.dhruven.bookstore.entity.Payment;
import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

import com.dhruven.bookstore.repository.PaymentRepository;

import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

@Service
public class OrderService
{
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(
            BookRepository bookRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository)
    {
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
    }
    
    @Transactional
    public OrderResponse placeOrder(OrderRequest request, String email)
    {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found"));

        Order order = new Order();
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        List<OrderItem> orderItems = new ArrayList<>();
        Set<Long> bookIds = new HashSet<>();

        List<OrderItemRequest> requestedItems =
                new ArrayList<>(request.getItems());

        requestedItems.sort(
                Comparator.comparing(OrderItemRequest::getBookId));

        for (OrderItemRequest itemRequest : requestedItems)
        {
            Long bookId = itemRequest.getBookId();
            Integer quantity = itemRequest.getQuantity();

            // Check duplicate book
            if (!bookIds.add(bookId))
            {
                throw new DuplicateOrderItemException(
                        "Duplicate book ID: " + bookId);
            }

            // Find and lock book
            Book book = bookRepository.findByIdForUpdate(bookId)
                    .orElseThrow(() -> new BookNotFoundException(
                            "Book not found with ID: " + bookId));

            // Check available stock
            if (book.getStock() < quantity)
            {
                throw new InsufficientStockException(
                        "Insufficient stock for book: "
                        + book.getTitle());
            }

            // Calculate subtotal
            BigDecimal subtotal = book.getPrice()
                    .multiply(BigDecimal.valueOf(quantity));

            // Create order item
            OrderItem orderItem = new OrderItem();

            orderItem.setOrder(order);
            orderItem.setBook(book);
            orderItem.setQuantity(quantity);
            orderItem.setUnitPrice(book.getPrice());
            orderItem.setSubtotal(subtotal);

            orderItems.add(orderItem);

            // Update available stock
            book.setStock(book.getStock() - quantity);

            bookRepository.save(book);

            // Calculate total amount
            totalAmount = totalAmount.add(subtotal);
        }

        // Save order
        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        // Save all order items
        orderItemRepository.saveAll(orderItems);

        return convertToOrderResponse(savedOrder);
    }	
    
    private OrderResponse convertToOrderResponse(Order order)
    {
        List<OrderItem> orderItems =
                orderItemRepository.findByOrderId(order.getId());

        List<OrderItemResponse> itemResponses = new ArrayList<>();

        for (OrderItem item : orderItems)
        {
            OrderItemResponse itemResponse = new OrderItemResponse(
                    item.getBook().getId(),
                    item.getBook().getTitle(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal());

            itemResponses.add(itemResponse);
        }

        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getUser().getName(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getOrderDate(),
                itemResponses);
    }
    
    @Transactional(readOnly = true)
    public Page<OrderResponse> getCustomerOrders(
            String email, int page, int size)
    {
        validatePagination(page, size);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found"));

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("orderDate").descending()
                    .and(Sort.by("id").descending()));

        Page<Order> orders =
                orderRepository.findByUserId(user.getId(), pageable);

        return orders.map(this::convertToOrderResponse);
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
    
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, String email)
    {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "User not found"));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with ID: " + orderId));

        // Verify order ownership
        if (user.getRole() != Role.ADMIN &&
                !order.getUser().getId().equals(user.getId()))
        {
            throw new OrderNotFoundException(
                    "Order not found with ID: " + orderId);
        }

        return convertToOrderResponse(order);
    }
    
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(
            OrderStatus status, int page, int size)
    {
        validatePagination(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("orderDate").descending()
                    .and(Sort.by("id").descending()));

        Page<Order> orders;

        if (status == null)
        {
            orders = orderRepository.findAll(pageable);
        }
        else
        {
            orders = orderRepository.findByStatus(status, pageable);
        }

        return orders.map(this::convertToOrderResponse);
    }
    
    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId, OrderStatus newStatus)
    {
        // Find and lock order
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found with ID: " + orderId));

        OrderStatus currentStatus = order.getStatus();

        // Validate status transition
        if (!isValidStatusTransition(currentStatus, newStatus))
        {
            throw new InvalidOrderStatusException(
                    "Cannot change order status from "
                    + currentStatus + " to " + newStatus);
        }

        // Validate payment before order status update
        Payment payment = validateOrderPayment(orderId);

        // Complete Cash on Delivery payment upon delivery
        if (newStatus == OrderStatus.DELIVERED
                && payment.getPaymentMethod()
                        == PaymentMethod.CASH_ON_DELIVERY
                && payment.getPaymentStatus()
                        == PaymentStatus.PENDING)
        {
            payment.setPaymentStatus(PaymentStatus.SUCCESS);

            paymentRepository.save(payment);
        }

        // Update order status
        order.setStatus(newStatus);

        Order updatedOrder = orderRepository.save(order);

        return convertToOrderResponse(updatedOrder);
    }
    
    private boolean isValidStatusTransition(
            OrderStatus currentStatus, OrderStatus newStatus)
    {
        if (newStatus == null)
        {
            return false;
        }

        return switch (currentStatus)
        {
            case PENDING -> newStatus == OrderStatus.CONFIRMED;

            case CONFIRMED -> newStatus == OrderStatus.SHIPPED;

            case SHIPPED -> newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };
    }
    
    @Transactional
    public OrderResponse cancelOrder(Long orderId, String email)
    {
        // Find authenticated user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        // Find and lock order
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found with ID: " + orderId));

        // Verify ownership or admin role
        if (user.getRole() != Role.ADMIN
                && !order.getUser().getId().equals(user.getId()))
        {
            throw new OrderNotFoundException(
                    "Order not found with ID: " + orderId);
        }

        // Validate order status
        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.CONFIRMED)
        {
            throw new InvalidOrderStatusException(
                    "Cannot cancel order with status: "
                    + order.getStatus());
        }

        // Retrieve order items
        List<OrderItem> orderItems =
                orderItemRepository.findByOrderId(orderId);

        // Maintain consistent locking order
        orderItems.sort(
                Comparator.comparing(item -> item.getBook().getId()));

        // Restore book stock
        for (OrderItem item : orderItems)
        {
            Long bookId = item.getBook().getId();

            Book book = bookRepository.findByIdForUpdate(bookId)
                    .orElseThrow(() ->
                            new BookNotFoundException(
                                    "Book not found with ID: " + bookId));

            book.setStock(
                    Math.addExact(book.getStock(), item.getQuantity()));

            bookRepository.save(book);
        }

        // Process automatic mock refund
        refundPayment(orderId);

        // Cancel order
        order.setStatus(OrderStatus.CANCELLED);

        Order cancelledOrder = orderRepository.save(order);

        return convertToOrderResponse(cancelledOrder);
    }
    
    private Payment validateOrderPayment(Long orderId)
    {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found for order: " + orderId));

        if (payment.getPaymentMethod()
                == PaymentMethod.CASH_ON_DELIVERY)
        {
            if (payment.getPaymentStatus() != PaymentStatus.PENDING
                    && payment.getPaymentStatus() != PaymentStatus.SUCCESS)
            {
                throw new InvalidPaymentException(
                        "Invalid Cash on Delivery payment status");
            }
        }
        else
        {
            if (payment.getPaymentStatus() != PaymentStatus.SUCCESS)
            {
                throw new InvalidPaymentException(
                        "Online payment must be completed");
            }
        }

        return payment;
    }
    
    private void refundPayment(Long orderId)
    {
        paymentRepository.findByOrderId(orderId)
                .ifPresent(payment ->
        {
            if (payment.getPaymentStatus() == PaymentStatus.SUCCESS)
            {
                payment.setPaymentStatus(PaymentStatus.REFUNDED);

                paymentRepository.save(payment);
            }
            else if (payment.getPaymentStatus() == PaymentStatus.PENDING)
            {
                payment.setPaymentStatus(PaymentStatus.CANCELLED);

                paymentRepository.save(payment);
            }
        });
    }
}