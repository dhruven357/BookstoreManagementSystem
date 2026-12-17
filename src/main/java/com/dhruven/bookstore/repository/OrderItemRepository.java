package com.dhruven.bookstore.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.dhruven.bookstore.entity.OrderItem;

@Repository
public interface OrderItemRepository 
        extends JpaRepository<OrderItem, Long>
{
    List<OrderItem> findByOrderId(Long orderId);

    List<OrderItem> findByBookId(Long bookId);

    boolean existsByBookId(Long bookId);
}