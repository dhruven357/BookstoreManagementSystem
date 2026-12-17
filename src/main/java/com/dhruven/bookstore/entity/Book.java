package com.dhruven.bookstore.entity;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

@Entity
@Table(name = "books")
public class Book 
{
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@NotBlank(message = "Book title is required")
	@Size(max = 200, message = "Title cannot exceed 200 characters")
	@Column(nullable = false, length = 200)
    private String title;

	@NotBlank(message = "Author name is required")
	@Size(max = 100, message = "Author cannot exceed 100 characters")
    @Column(nullable = false, length = 100)
    private String author;

	@NotBlank(message = "ISBN is required")
	@Size(max = 20, message = "ISBN cannot exceed 20 characters")
    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

	@NotBlank(message = "Category is required")
	@Size(max = 100, message = "Category cannot exceed 100 characters")
    @Column(nullable = false, length = 100)
    private String category;

	@Size(max = 2000, message = "Description cannot exceed 2000 characters")
    @Column(length = 2000)
    private String description;

	@NotNull(message = "Price is required")
	@DecimalMin(value = "0.01", message = "Price must be greater than zero")
	@Digits(integer = 8, fraction = 2, message = "Invalid price format")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

	@NotNull(message = "Stock quantity is required")
	@Min(value = 0, message = "Stock cannot be negative")
    @Column(nullable = false)
    private Integer stock;
    
    public Book()
    {
    	
    }
    
    public Book(String title, String author, String isbn,
            String category, String description,
            BigDecimal price, Integer stock)
    {
    	this.title = title;
    	this.author = author;
    	this.isbn = isbn;
    	this.category = category;
    	this.description = description;
    	this.price = price;
    	this.stock = stock;
    }

	public Long getId() 
	{
		return id;
	}

	public void setId(Long id) 
	{
		this.id = id;
	}

	public String getTitle() 
	{
		return title;
	}

	public void setTitle(String title) 
	{
		this.title = title;
	}

	public String getAuthor() 
	{
		return author;
	}

	public void setAuthor(String author) 
	{
		this.author = author;
	}

	public String getIsbn() 
	{
		return isbn;
	}

	public void setIsbn(String isbn) 
	{
		this.isbn = isbn;
	}

	public String getCategory() 
	{
		return category;
	}

	public void setCategory(String category) 
	{
		this.category = category;
	}

	public String getDescription() 
	{
		return description;
	}

	public void setDescription(String description) 
	{
		this.description = description;
	}

	public BigDecimal getPrice() 
	{
		return price;
	}

	public void setPrice(BigDecimal price) 
	{
		this.price = price;
	}

	public Integer getStock() 
	{
		return stock;
	}

	public void setStock(Integer stock) 
	{
		this.stock = stock;
	}
}
