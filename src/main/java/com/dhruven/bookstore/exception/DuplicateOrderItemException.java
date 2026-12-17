package com.dhruven.bookstore.exception;

public class DuplicateOrderItemException extends RuntimeException
{
	private static final long serialVersionUID = 1L;
    public DuplicateOrderItemException(String message)
    {
        super(message);
    }
}