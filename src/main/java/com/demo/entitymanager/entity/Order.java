package com.demo.entitymanager.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "thread_name")
    private String threadName;

    public Order() {}

    public Order(String product, Integer quantity) {
        this.product = product;
        this.quantity = quantity;
        this.threadName = Thread.currentThread().getName();
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getProduct() { return product; }
    public Integer getQuantity() { return quantity; }
    public Instant getCreatedAt() { return createdAt; }
    public String getThreadName() { return threadName; }
}
