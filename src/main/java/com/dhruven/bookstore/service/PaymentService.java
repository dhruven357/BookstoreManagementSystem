package com.dhruven.bookstore.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dhruven.bookstore.dto.PaymentRequest;
import com.dhruven.bookstore.dto.PaymentResponse;

import com.dhruven.bookstore.entity.Order;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.entity.Payment;
import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;
import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.entity.Role;

import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.PaymentAlreadyCompletedException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

import com.dhruven.bookstore.repository.OrderRepository;
import com.dhruven.bookstore.repository.PaymentRepository;
import com.dhruven.bookstore.repository.UserRepository;

import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Service
public class PaymentService
{
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    // Constructor Injection
    public PaymentService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            UserRepository userRepository)
    {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
    }
    
    @Transactional
    public PaymentResponse processPayment(
            PaymentRequest request, String email)
    {
        // Find customer
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        // Find and lock order
        Order order = orderRepository
                .findByIdForUpdate(request.getOrderId())
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found with ID: "
                                + request.getOrderId()));

        // Verify order ownership
        if (!order.getUser().getId().equals(user.getId()))
        {
            throw new OrderNotFoundException(
                    "Order not found with ID: "
                    + request.getOrderId());
        }

        // Find existing payment or create a new payment
        Payment payment = paymentRepository
                .findByOrderId(order.getId())
                .orElseGet(Payment::new);

        // Prevent duplicate successful payment
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS)
        {
            throw new PaymentAlreadyCompletedException(
                    "Payment already completed for order: "
                    + order.getId());
        }

        // Prevent payment for refunded orders
        if (payment.getPaymentStatus() == PaymentStatus.REFUNDED)
        {
            throw new InvalidPaymentException(
                    "Payment has already been refunded");
        }

        // Validate order status
        if (order.getStatus() != OrderStatus.PENDING)
        {
            throw new InvalidPaymentException(
                    "Payment is not allowed for order status: "
                    + order.getStatus());
        }

        // Set payment details
        payment.setOrder(order);
        payment.setAmount(order.getTotalAmount());
        payment.setPaymentMethod(request.getPaymentMethod());

        // Generate unique mock transaction ID
        payment.setTransactionId(
                "TXN-" + UUID.randomUUID().toString());

        // Mock payment processing
        if (request.getPaymentMethod()
                == PaymentMethod.CASH_ON_DELIVERY)
        {
            payment.setPaymentStatus(PaymentStatus.PENDING);
        }
        else if (request.isSimulateFailure())
        {
            payment.setPaymentStatus(PaymentStatus.FAILED);
        }
        else
        {
            payment.setPaymentStatus(PaymentStatus.SUCCESS);
        }

        // Save payment
        Payment savedPayment = paymentRepository.save(payment);

        return convertToPaymentResponse(savedPayment);
    }
    
    private PaymentResponse convertToPaymentResponse(Payment payment)
    {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getTransactionId(),
                payment.getPaymentDate()
        );
    }
    
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(
            Long orderId, String email)
    {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        Order order = orderRepository.findById(orderId)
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

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found for order: " + orderId));

        return convertToPaymentResponse(payment);
    }
}