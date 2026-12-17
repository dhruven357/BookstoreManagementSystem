
package com.dhruven.bookstore.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dhruven.bookstore.dto.PaymentRequest;
import com.dhruven.bookstore.dto.PaymentResponse;
import com.dhruven.bookstore.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/payments")
@Tag(
    name = "Payment Management",
    description = "APIs for processing simulated payments and retrieving payment details"
)
@SecurityRequirement(name = "bearerAuth")
public class PaymentController
{
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService)
    {
        this.paymentService = paymentService;
    }

    // 1. Process Payment

    @Operation(
        summary = "Process order payment",
        description = "Allows a customer to process a simulated payment "
                    + "using UPI, Credit Card, Debit Card, Net Banking "
                    + "or Cash on Delivery. Failed payments can be retried "
                    + "while the order is pending."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Payment processed with simulated payment status"),
        @ApiResponse(responseCode = "400", description = "Invalid payment request"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Customer access required"),
        @ApiResponse(responseCode = "404", description = "Order not found or not accessible"),
        @ApiResponse(responseCode = "409", description = "Payment already completed or invalid order status")
    })
    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(
            @Valid @RequestBody PaymentRequest request,
            @Parameter(hidden = true)
            Authentication authentication)
    {
        PaymentResponse response = paymentService.processPayment(
                request,
                authentication.getName()
        );

        return ResponseEntity.ok(response);
    }

    // 2. Get Payment Details by Order ID

    @Operation(
        summary = "Get payment details by order ID",
        description = "Allows customers to view payment details for their "
                    + "own orders and admins to view payment details "
                    + "for any order"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Payment details retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid order ID"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied"),
        @ApiResponse(responseCode = "404", description = "Order or payment not found or not accessible")
    })
    @GetMapping("/order/{orderId}")
    public ResponseEntity<PaymentResponse> getPaymentByOrderId(
            @PathVariable("orderId") Long orderId,
            @Parameter(hidden = true)
            Authentication authentication)
    {
        return ResponseEntity.ok(
                paymentService.getPaymentByOrderId(
                        orderId,
                        authentication.getName()
                )
        );
    }
}
