package com.dhruven.bookstore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.dhruven.bookstore.entity.OrderStatus;

public class OrderResponse
{
    private Long orderId;
    private Long userId;
    private String customerName;
    private BigDecimal totalAmount;
    private OrderStatus status;
    private LocalDateTime orderDate;
    private List<OrderItemResponse> items;

    public OrderResponse()
    {
    }

    public OrderResponse(Long orderId, Long userId,
            String customerName, BigDecimal totalAmount,
            OrderStatus status, LocalDateTime orderDate,
            List<OrderItemResponse> items)
    {
        this.orderId = orderId;
        this.userId = userId;
        this.customerName = customerName;
        this.totalAmount = totalAmount;
        this.status = status;
        this.orderDate = orderDate;
        this.items = items;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public String getCustomerName()
    {
        return customerName;
    }

    public BigDecimal getTotalAmount()
    {
        return totalAmount;
    }

    public OrderStatus getStatus()
    {
        return status;
    }

    public LocalDateTime getOrderDate()
    {
        return orderDate;
    }

    public List<OrderItemResponse> getItems()
    {
        return items;
    }
}