package com.example.orders.orders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;


@Entity
@Table(name = "orders") 
public class Orders {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private Status status; 

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum Status {
        PENDING,
        COMPLETED,
        CANCELLED;
        
        //
        public boolean canTransitionTo(Status target) {
        return this == PENDING && (target == COMPLETED || target == CANCELLED);
        }
    }


    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        updatedAt = createdAt;
        if (status == null) status = Status.PENDING;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public Orders() {
        status = Status.PENDING; 
        createdAt = updatedAt = LocalDateTime.now();
    }

    public Orders(String customerName, BigDecimal amount) {
        this.customerName = customerName;
        this.amount = amount;
        this.status = Status.PENDING; 
        this.createdAt = this.updatedAt = LocalDateTime.now();
    }

    public String toString() {
        return "Orders{id=" + id + ", customerName='" + customerName + "', amount=" + amount +
               ", status=" + status + ", createdAt=" + createdAt + ", updatedAt=" + updatedAt + "}";
    }
}