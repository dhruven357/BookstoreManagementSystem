package com.dhruven.bookstore.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.dhruven.bookstore.entity.Payment;

@Repository
public interface PaymentRepository
        extends JpaRepository<Payment, Long>
{
    Optional<Payment> findByOrderId(Long orderId);

    Optional<Payment> findByTransactionId(String transactionId);

    boolean existsByOrderId(Long orderId);
}