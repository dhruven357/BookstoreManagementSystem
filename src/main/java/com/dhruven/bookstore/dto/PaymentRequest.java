package com.dhruven.bookstore.dto;

import com.dhruven.bookstore.entity.PaymentMethod;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class PaymentRequest
{
    @NotNull(message = "Order ID is required")
    @Positive(message = "Order ID must be positive")
    private Long orderId;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    private boolean simulateFailure = false;

    public PaymentRequest()
    {
    }

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public PaymentMethod getPaymentMethod()
    {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod)
    {
        this.paymentMethod = paymentMethod;
    }

    public boolean isSimulateFailure()
    {
        return simulateFailure;
    }

    public void setSimulateFailure(boolean simulateFailure)
    {
        this.simulateFailure = simulateFailure;
    }
}