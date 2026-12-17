
package com.dhruven.bookstore.controller;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dhruven.bookstore.dto.OrderRequest;
import com.dhruven.bookstore.dto.OrderResponse;
import com.dhruven.bookstore.entity.OrderStatus;
import com.dhruven.bookstore.service.OrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
@Tag(
    name = "Order Management",
    description = "APIs for placing, tracking, managing and cancelling orders"
)
@SecurityRequirement(name = "bearerAuth")
public class OrderController
{
    private final OrderService orderService;

    public OrderController(OrderService orderService)
    {
        this.orderService = orderService;
    }

    // 1. Place Order

    @Operation(
        summary = "Place a new order",
        description = "Allows a customer to place an order and reserve book stock"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Order placed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid order details or duplicate items"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Customer access required"),
        @ApiResponse(responseCode = "404", description = "Book not found"),
        @ApiResponse(responseCode = "409", description = "Insufficient book stock")
    })
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(
            @Valid @RequestBody OrderRequest request,
            Authentication authentication)
    {
        OrderResponse response = orderService.placeOrder(
                request,
                authentication.getName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get Customer Orders

    @Operation(
        summary = "Get my orders",
        description = "Retrieve orders belonging to the authenticated customer with pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Customer orders retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid pagination parameters"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Customer access required")
    })
    @GetMapping("/my-orders")
    public ResponseEntity<Page<OrderResponse>> getCustomerOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication authentication)
    {
        return ResponseEntity.ok(
                orderService.getCustomerOrders(
                        authentication.getName(),
                        page,
                        size
                )
        );
    }

    // 3. Get Order by ID

    @Operation(
        summary = "Get order by ID",
        description = "Allows customers to view their own orders and admins to view any order"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid order ID"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied"),
        @ApiResponse(responseCode = "404", description = "Order not found or not accessible")
    })
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable("id") Long id,
            Authentication authentication)
    {
        return ResponseEntity.ok(
                orderService.getOrderById(
                        id,
                        authentication.getName()
                )
        );
    }

    // 4. Get All Orders - Admin

    @Operation(
        summary = "Get all orders",
        description = "Allows an admin to retrieve all orders with optional status filtering and pagination"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid status or pagination parameters"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required")
    })
    @GetMapping
    public ResponseEntity<Page<OrderResponse>> getAllOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size)
    {
        return ResponseEntity.ok(
                orderService.getAllOrders(
                        status,
                        page,
                        size
                )
        );
    }

    // 5. Update Order Status - Admin

    @Operation(
        summary = "Update order status",
        description = "Allows an admin to confirm, ship or deliver an order after payment validation"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order status updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid order ID or status"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Admin access required"),
        @ApiResponse(responseCode = "404", description = "Order or payment not found"),
        @ApiResponse(responseCode = "409", description = "Invalid status transition or incomplete payment")
    })
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable("id") Long id,
            @RequestParam("status") OrderStatus status)
    {
        return ResponseEntity.ok(
                orderService.updateOrderStatus(id, status)
        );
    }

    // 6. Cancel Order

    @Operation(
        summary = "Cancel an order",
        description = "Cancel a pending or confirmed order, restore book stock and update the simulated payment or refund status"
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Order cancelled successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid order ID"),
        @ApiResponse(responseCode = "401", description = "Authentication required"),
        @ApiResponse(responseCode = "403", description = "Access denied"),
        @ApiResponse(responseCode = "404", description = "Order not found or not accessible"),
        @ApiResponse(responseCode = "409", description = "Order cannot be cancelled in its current status")
    })
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable("id") Long id,
            Authentication authentication)
    {
        return ResponseEntity.ok(
                orderService.cancelOrder(
                        id,
                        authentication.getName()
                )
        );
    }
}
