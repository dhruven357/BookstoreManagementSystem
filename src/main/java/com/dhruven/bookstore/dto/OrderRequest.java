package com.dhruven.bookstore.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class OrderRequest
{
    @NotEmpty(message = "Order must contain at least one item")
    @Size(max = 50, message = "Order cannot contain more than 50 items")
    @Valid
    private List<@NotNull OrderItemRequest> items;

    public OrderRequest()
    {
    }

    public List<OrderItemRequest> getItems()
    {
        return items;
    }

    public void setItems(List<OrderItemRequest> items)
    {
        this.items = items;
    }
}