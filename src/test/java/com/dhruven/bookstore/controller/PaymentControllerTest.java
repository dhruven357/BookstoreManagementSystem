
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

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.dhruven.bookstore.dto.PaymentRequest;
import com.dhruven.bookstore.dto.PaymentResponse;

import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

import com.dhruven.bookstore.service.PaymentService;

import com.dhruven.bookstore.exception.GlobalExceptionHandler;
import com.dhruven.bookstore.exception.OrderNotFoundException;
import com.dhruven.bookstore.exception.PaymentNotFoundException;
import com.dhruven.bookstore.exception.PaymentAlreadyCompletedException;
import com.dhruven.bookstore.exception.InvalidPaymentException;

@ExtendWith(MockitoExtension.class)
public class PaymentControllerTest
{
    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PaymentController paymentController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private PaymentRequest paymentRequest;
    private PaymentResponse paymentResponse;

    private Authentication customerAuthentication;
    private Authentication adminAuthentication;

    private final String customerEmail =
            "dhruven@example.com";

    private final String adminEmail =
            "admin@example.com";

    private final Long orderId = 4L;
    private final Long paymentId = 1L;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders
                .standaloneSetup(paymentController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper();

        customerAuthentication =
                new UsernamePasswordAuthenticationToken(
                        customerEmail,
                        null,
                        List.of()
                );

        adminAuthentication =
                new UsernamePasswordAuthenticationToken(
                        adminEmail,
                        null,
                        List.of()
                );

        paymentRequest = new PaymentRequest();

        paymentRequest.setOrderId(orderId);
        paymentRequest.setPaymentMethod(PaymentMethod.UPI);
        paymentRequest.setSimulateFailure(false);

        paymentResponse = createPaymentResponse(
                PaymentMethod.UPI,
                PaymentStatus.SUCCESS
        );
    }

    // Helper: Create payment response

    private PaymentResponse createPaymentResponse(
            PaymentMethod method,
            PaymentStatus status)
    {
        return new PaymentResponse(
                paymentId,
                orderId,
                new BigDecimal("1198.00"),
                method,
                status,
                "TXN-TEST-12345",
                LocalDateTime.now()
        );
    }

    // 1. Test Successful UPI Payment

    @Test
    void testSuccessfulUpiPayment() throws Exception
    {
        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(paymentResponse);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.amount").value(1198.00))
                .andExpect(jsonPath("$.paymentMethod")
                        .value("UPI"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"))
                .andExpect(jsonPath("$.transactionId")
                        .value("TXN-TEST-12345"))
                .andExpect(jsonPath("$.paymentDate").exists());

        verify(paymentService).processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)
        );
    }

    // 2. Test Credit Card Payment

    @Test
    void testCreditCardPayment() throws Exception
    {
        paymentRequest.setPaymentMethod(
                PaymentMethod.CREDIT_CARD
        );

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.CREDIT_CARD,
                        PaymentStatus.SUCCESS
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod")
                        .value("CREDIT_CARD"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));
    }

    // 3. Test Debit Card Payment

    @Test
    void testDebitCardPayment() throws Exception
    {
        paymentRequest.setPaymentMethod(
                PaymentMethod.DEBIT_CARD
        );

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.DEBIT_CARD,
                        PaymentStatus.SUCCESS
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod")
                        .value("DEBIT_CARD"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));
    }

    // 4. Test Net Banking Payment

    @Test
    void testNetBankingPayment() throws Exception
    {
        paymentRequest.setPaymentMethod(
                PaymentMethod.NET_BANKING
        );

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.NET_BANKING,
                        PaymentStatus.SUCCESS
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod")
                        .value("NET_BANKING"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));
    }

    // 5. Test Cash on Delivery Payment

    @Test
    void testCashOnDeliveryPayment() throws Exception
    {
        paymentRequest.setPaymentMethod(
                PaymentMethod.CASH_ON_DELIVERY
        );

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.CASH_ON_DELIVERY,
                        PaymentStatus.PENDING
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod")
                        .value("CASH_ON_DELIVERY"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("PENDING"));
    }

    // 6. Test Simulated Payment Failure

    @Test
    void testPaymentFailure() throws Exception
    {
        paymentRequest.setSimulateFailure(true);

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.UPI,
                        PaymentStatus.FAILED
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus")
                        .value("FAILED"));

        verify(paymentService).processPayment(
                argThat(PaymentRequest::isSimulateFailure),
                eq(customerEmail)
        );
    }

    // 7. Test Retry Failed Payment

    @Test
    void testRetryFailedPayment() throws Exception
    {
        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.UPI,
                        PaymentStatus.FAILED
                ))
                .thenReturn(paymentResponse);

        paymentRequest.setSimulateFailure(true);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus")
                        .value("FAILED"));

        paymentRequest.setSimulateFailure(false);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));

        verify(paymentService, times(2)).processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)
        );
    }

    // 8. Test Duplicate Payment

    @Test
    void testPaymentAlreadyCompleted() throws Exception
    {
        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenThrow(new PaymentAlreadyCompletedException(
                        "Payment already completed for order: 4"
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Payment already completed for order: 4"));
    }

    // 9. Test Payment for Cancelled Order

    @Test
    void testPaymentForCancelledOrder() throws Exception
    {
        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenThrow(new InvalidPaymentException(
                        "Payment is not allowed for order status: CANCELLED"
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // 10. Test Payment for Nonexistent Order

    @Test
    void testPaymentOrderNotFound() throws Exception
    {
        paymentRequest.setOrderId(99999L);

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq(customerEmail)))
                .thenThrow(new OrderNotFoundException(
                        "Order not found with ID: 99999"
                ));

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 11. Test Payment for Another Customer's Order

    @Test
    void testCustomerCannotPayForAnotherOrder() throws Exception
    {
        Authentication anotherCustomer =
                new UsernamePasswordAuthenticationToken(
                        "rahul@example.com",
                        null,
                        List.of()
                );

        when(paymentService.processPayment(
                any(PaymentRequest.class),
                eq("rahul@example.com")))
                .thenThrow(new OrderNotFoundException(
                        "Order not found with ID: 4"
                ));

        mockMvc.perform(post("/api/payments")
                .principal(anotherCustomer)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 12. Test Missing Order ID

    @Test
    void testPaymentWithMissingOrderId() throws Exception
    {
        paymentRequest.setOrderId(null);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 13. Test Negative Order ID

    @Test
    void testPaymentWithNegativeOrderId() throws Exception
    {
        paymentRequest.setOrderId(-4L);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 14. Test Missing Payment Method

    @Test
    void testMissingPaymentMethod() throws Exception
    {
        paymentRequest.setPaymentMethod(null);

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        paymentRequest)))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 15. Test Invalid Payment Method

    @Test
    void testInvalidPaymentMethod() throws Exception
    {
        String invalidRequest = """
                {
                    "orderId": 4,
                    "paymentMethod": "BITCOIN"
                }
                """;

        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 16. Test Invalid JSON

    @Test
    void testInvalidJsonRequest() throws Exception
    {
        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json}"))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 17. Test Get Payment by Order ID

    @Test
    void testGetPaymentByOrderId() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                orderId, customerEmail))
                .thenReturn(paymentResponse);

        mockMvc.perform(get("/api/payments/order/4")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.amount").value(1198.00))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));

        verify(paymentService).getPaymentByOrderId(
                orderId, customerEmail
        );
    }

    // 18. Test Payment Not Found

    @Test
    void testPaymentNotFound() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                orderId, customerEmail))
                .thenThrow(new PaymentNotFoundException(
                        "Payment not found for order: 4"
                ));

        mockMvc.perform(get("/api/payments/order/4")
                .principal(customerAuthentication))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Payment not found for order: 4"));
    }

    // 19. Test Unauthorized Payment Viewing

    @Test
    void testCustomerCannotViewAnotherPayment() throws Exception
    {
        Authentication anotherCustomer =
                new UsernamePasswordAuthenticationToken(
                        "rahul@example.com",
                        null,
                        List.of()
                );

        when(paymentService.getPaymentByOrderId(
                orderId, "rahul@example.com"))
                .thenThrow(new OrderNotFoundException(
                        "Order not found with ID: 4"
                ));

        mockMvc.perform(get("/api/payments/order/4")
                .principal(anotherCustomer))

                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // 20. Test Admin Viewing Customer Payment

    @Test
    void testAdminCanViewCustomerPayment() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                orderId, adminEmail))
                .thenReturn(paymentResponse);

        mockMvc.perform(get("/api/payments/order/4")
                .principal(adminAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(4))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("SUCCESS"));

        verify(paymentService).getPaymentByOrderId(
                orderId, adminEmail
        );
    }

    // 21. Test Get Refunded Payment

    @Test
    void testGetRefundedPayment() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                orderId, customerEmail))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.UPI,
                        PaymentStatus.REFUNDED
                ));

        mockMvc.perform(get("/api/payments/order/4")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus")
                        .value("REFUNDED"));
    }

    // 22. Test Get Cancelled COD Payment

    @Test
    void testGetCancelledCodPayment() throws Exception
    {
        when(paymentService.getPaymentByOrderId(
                orderId, customerEmail))
                .thenReturn(createPaymentResponse(
                        PaymentMethod.CASH_ON_DELIVERY,
                        PaymentStatus.CANCELLED
                ));

        mockMvc.perform(get("/api/payments/order/4")
                .principal(customerAuthentication))

                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentMethod")
                        .value("CASH_ON_DELIVERY"))
                .andExpect(jsonPath("$.paymentStatus")
                        .value("CANCELLED"));
    }

    // 23. Test Invalid Order ID Type

    @Test
    void testInvalidOrderIdType() throws Exception
    {
        mockMvc.perform(get("/api/payments/order/abc")
                .principal(customerAuthentication))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }

    // 24. Test Empty Payment Request Body

    @Test
    void testEmptyPaymentRequestBody() throws Exception
    {
        mockMvc.perform(post("/api/payments")
                .principal(customerAuthentication)
                .contentType(MediaType.APPLICATION_JSON))

                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(paymentService);
    }
}
