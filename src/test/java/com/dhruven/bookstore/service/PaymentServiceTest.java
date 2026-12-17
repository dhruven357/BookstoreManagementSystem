
package com.dhruven.bookstore.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.dhruven.bookstore.dto.PaymentRequest;
import com.dhruven.bookstore.dto.PaymentResponse;

import com.dhruven.bookstore.entity.User;
import com.dhruven.bookstore.entity.Role;
import com.dhruven.bookstore.entity.Order;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.entity.Payment;
import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.PaymentAlreadyCompletedException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

import com.dhruven.bookstore.repository.PaymentRepository;
import com.dhruven.bookstore.repository.OrderRepository;
import com.dhruven.bookstore.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest
{
    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PaymentService paymentService;

    private User user;
    private Order order;
    private Payment payment;
    private PaymentRequest request;

    private final String email = "dhruven@example.com";
    private final Long orderId = 4L;
    private final Long paymentId = 1L;

    @BeforeEach
    void setUp()
    {
        // Customer data
        user = new User();

        user.setId(1L);
        user.setName("Dhruven Bhatol");
        user.setEmail(email);
        user.setRole(Role.CUSTOMER);

        // Order data
        order = spy(new Order());

        lenient().doReturn(orderId)
                .when(order).getId();

        order.setUser(user);
        order.setTotalAmount(new BigDecimal("1198.00"));
        order.setStatus(OrderStatus.PENDING);

        // Payment data
        payment = spy(new Payment());

        lenient().doReturn(paymentId)
                .when(payment).getId();

        payment.setOrder(order);
        payment.setAmount(new BigDecimal("1198.00"));
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setTransactionId("TXN-TEST-12345");

        // Payment request
        request = new PaymentRequest();

        request.setOrderId(orderId);
        request.setPaymentMethod(PaymentMethod.UPI);
        request.setSimulateFailure(false);
    }

    // Helper: Mock customer and order lookup

    private void mockCustomerAndOrder()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));
    }

    // Helper: Mock saving payment

    private void mockPaymentSave()
    {
        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {

                    Payment savedPayment =
                            invocation.getArgument(0);

                    Payment persistedPayment =
                            spy(savedPayment);

                    doReturn(paymentId)
                            .when(persistedPayment).getId();

                    return persistedPayment;
                });
    }

    // Helper: Mock new payment

    private void mockNewPayment()
    {
        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        mockPaymentSave();
    }

    // 1. Test Successful UPI Payment

    @Test
    void testSuccessfulUpiPayment()
    {
        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertNotNull(response);
        assertEquals(paymentId, response.getPaymentId());
        assertEquals(orderId, response.getOrderId());

        assertEquals(
                new BigDecimal("1198.00"),
                response.getAmount()
        );

        assertEquals(
                PaymentMethod.UPI,
                response.getPaymentMethod()
        );

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );

        assertNotNull(response.getTransactionId());

        assertTrue(
                response.getTransactionId().startsWith("TXN-")
        );

        assertNotNull(response.getPaymentDate());

        verify(paymentRepository).save(any(Payment.class));
    }

    // 2. Test Credit Card Payment

    @Test
    void testSuccessfulCreditCardPayment()
    {
        request.setPaymentMethod(PaymentMethod.CREDIT_CARD);

        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(
                PaymentMethod.CREDIT_CARD,
                response.getPaymentMethod()
        );

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );
    }

    // 3. Test Debit Card Payment

    @Test
    void testSuccessfulDebitCardPayment()
    {
        request.setPaymentMethod(PaymentMethod.DEBIT_CARD);

        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(
                PaymentMethod.DEBIT_CARD,
                response.getPaymentMethod()
        );

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );
    }

    // 4. Test Net Banking Payment

    @Test
    void testSuccessfulNetBankingPayment()
    {
        request.setPaymentMethod(PaymentMethod.NET_BANKING);

        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(
                PaymentMethod.NET_BANKING,
                response.getPaymentMethod()
        );

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );
    }

    // 5. Test Cash on Delivery Payment

    @Test
    void testCashOnDeliveryPayment()
    {
        request.setPaymentMethod(
                PaymentMethod.CASH_ON_DELIVERY
        );

        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(
                PaymentMethod.CASH_ON_DELIVERY,
                response.getPaymentMethod()
        );

        assertEquals(
                PaymentStatus.PENDING,
                response.getPaymentStatus()
        );

        verify(paymentRepository).save(any(Payment.class));
    }

    // 6. Test Simulated Payment Failure

    @Test
    void testPaymentFailure()
    {
        request.setSimulateFailure(true);

        mockNewPayment();

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(
                PaymentStatus.FAILED,
                response.getPaymentStatus()
        );

        assertEquals(
                new BigDecimal("1198.00"),
                response.getAmount()
        );

        verify(paymentRepository).save(any(Payment.class));
    }

    // 7. Test Retry Failed Payment

    @Test
    void testRetryFailedPayment()
    {
        payment.setPaymentStatus(PaymentStatus.FAILED);

        String oldTransactionId =
                payment.getTransactionId();

        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.save(payment))
                .thenReturn(payment);

        PaymentResponse response =
                paymentService.processPayment(request, email);

        assertEquals(paymentId, response.getPaymentId());

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );

        assertNotEquals(
                oldTransactionId,
                response.getTransactionId()
        );

        verify(paymentRepository).save(payment);
    }

    // 8. Test Duplicate Successful Payment

    @Test
    void testPaymentAlreadyCompleted()
    {
        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        assertThrows(
                PaymentAlreadyCompletedException.class,
                () -> paymentService.processPayment(
                        request, email
                )
        );

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // 9. Test Refunded Payment Cannot Be Processed Again

    @Test
    void testRefundedPaymentCannotBeProcessed()
    {
        payment.setPaymentStatus(PaymentStatus.REFUNDED);

        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.processPayment(
                        request, email
                )
        );

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // 10. Test Payment for Cancelled Order

    @Test
    void testPaymentForCancelledOrder()
    {
        order.setStatus(OrderStatus.CANCELLED);

        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.processPayment(
                        request, email
                )
        );

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // 11. Test Payment for Confirmed Order

    @Test
    void testPaymentForConfirmedOrder()
    {
        order.setStatus(OrderStatus.CONFIRMED);

        mockCustomerAndOrder();

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.processPayment(
                        request, email
                )
        );

        verify(paymentRepository, never())
                .save(any(Payment.class));
    }

    // 12. Test Payment for Nonexistent Order

    @Test
    void testPaymentOrderNotFound()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> paymentService.processPayment(
                        request, email
                )
        );

        verifyNoInteractions(paymentRepository);
    }

    // 13. Test Customer Cannot Pay for Another Customer's Order

    @Test
    void testCustomerCannotPayForAnotherCustomerOrder()
    {
        User anotherCustomer = new User();

        anotherCustomer.setId(99L);
        anotherCustomer.setEmail("rahul@example.com");
        anotherCustomer.setRole(Role.CUSTOMER);

        when(userRepository.findByEmail("rahul@example.com"))
                .thenReturn(Optional.of(anotherCustomer));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                OrderNotFoundException.class,
                () -> paymentService.processPayment(
                        request, "rahul@example.com"
                )
        );

        verifyNoInteractions(paymentRepository);
    }

    // 14. Test Get Payment by Order ID

    @Test
    void testGetPaymentByOrderId()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        PaymentResponse response =
                paymentService.getPaymentByOrderId(
                        orderId, email
                );

        assertNotNull(response);
        assertEquals(paymentId, response.getPaymentId());
        assertEquals(orderId, response.getOrderId());

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );

        assertEquals(
                PaymentMethod.UPI,
                response.getPaymentMethod()
        );

        assertEquals(
                new BigDecimal("1198.00"),
                response.getAmount()
        );

        assertEquals(
                "TXN-TEST-12345",
                response.getTransactionId()
        );
    }

    // 15. Test Payment Not Found

    @Test
    void testPaymentNotFound()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                PaymentNotFoundException.class,
                () -> paymentService.getPaymentByOrderId(
                        orderId, email
                )
        );
    }

    // 16. Test Customer Cannot View Another Customer's Payment

    @Test
    void testCustomerCannotViewAnotherCustomerPayment()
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
                () -> paymentService.getPaymentByOrderId(
                        orderId, "rahul@example.com"
                )
        );

        verifyNoInteractions(paymentRepository);
    }

    // 17. Test Admin Can View Customer Payment

    @Test
    void testAdminCanViewCustomerPayment()
    {
        User admin = new User();

        admin.setId(3L);
        admin.setEmail("admin@example.com");
        admin.setRole(Role.ADMIN);

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        when(paymentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(payment));

        PaymentResponse response =
                paymentService.getPaymentByOrderId(
                        orderId, "admin@example.com"
                );

        assertNotNull(response);
        assertEquals(paymentId, response.getPaymentId());
        assertEquals(orderId, response.getOrderId());

        assertEquals(
                PaymentStatus.SUCCESS,
                response.getPaymentStatus()
        );
    }

    // 18. Test Get Payment for Nonexistent Order

    @Test
    void testGetPaymentForNonexistentOrder()
    {
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                OrderNotFoundException.class,
                () -> paymentService.getPaymentByOrderId(
                        orderId, email
                )
        );

        verifyNoInteractions(paymentRepository);
    }
}
