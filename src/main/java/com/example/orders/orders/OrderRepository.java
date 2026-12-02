package com.example.orders.orders;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.orders.orders.Orders.Status;

@Repository
public interface OrderRepository extends JpaRepository<Orders, Long> {
    // 3.3 Obtinere lista comenzilor (filtrare după status, paginare, sortare)
    public Page<Orders> findByStatus(Status status, Pageable pageable);

    // 3.5 Obține suma totală a comenzilor cu un anumit status
    // facem selectul din db, sa facem suma fara paginatie
    @Query("SELECT COALESCE(SUM(o.amount), 0) FROM Orders o WHERE o.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") Status status);
}

