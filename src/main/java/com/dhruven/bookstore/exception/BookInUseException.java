package com.dhruven.bookstore.exception;

public class BookInUseException extends RuntimeException
{
	private static final long serialVersionUID = 1L;
    public BookInUseException(String message)
    {
        super(message);
    }
}