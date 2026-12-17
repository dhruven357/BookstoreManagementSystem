package com.dhruven.bookstore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.dhruven.bookstore.entity.PaymentMethod;
import com.dhruven.bookstore.entity.PaymentStatus;

public class PaymentResponse
{
    private Long paymentId;
    private Long orderId;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private String transactionId;
    private LocalDateTime paymentDate;

    // Default Constructor
    public PaymentResponse()
    {
    }

    // Parameterized Constructor
    public PaymentResponse(Long paymentId,
                           Long orderId,
                           BigDecimal amount,
                           PaymentMethod paymentMethod,
                           PaymentStatus paymentStatus,
                           String transactionId,
                           LocalDateTime paymentDate)
    {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.transactionId = transactionId;
        this.paymentDate = paymentDate;
    }

    // Getters

    public Long getPaymentId()
    {
        return paymentId;
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public BigDecimal getAmount()
    {
        return amount;
    }

    public PaymentMethod getPaymentMethod()
    {
        return paymentMethod;
    }

    public PaymentStatus getPaymentStatus()
    {
        return paymentStatus;
    }

    public String getTransactionId()
    {
        return transactionId;
    }

    public LocalDateTime getPaymentDate()
    {
        return paymentDate;
    }
}