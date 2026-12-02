package com.example.orders.orders;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.orders.orders.Orders.Status;
import com.example.orders.orders.dto.CreateOrderRequest;
import com.example.orders.orders.dto.OrderResponse;
import com.example.orders.orders.dto.PageResponse;
import com.example.orders.orders.errors.InvalidStatusTransitionException;
import com.example.orders.orders.errors.OrderNotFoundException;

@Service
public class OrdersService {

    private final OrderRepository orderRepository;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("amount", "createdAt");

    @Autowired
    public OrdersService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }
    
    public List<Orders> getOrders() {
        return orderRepository.findAll();
    }

    private OrderResponse toResponse(Orders o) {
        return new OrderResponse(o.getId(), o.getCustomerName(), o.getAmount(),
                o.getStatus(), o.getCreatedAt(), o.getUpdatedAt());
    }

    // 3.1 Creează o comandă nouă
    public OrderResponse create(CreateOrderRequest request) {
        Orders order = new Orders();
        order.setCustomerName(request.customerName());
        order.setAmount(request.amount());
        order.setStatus(Status.PENDING);

        Orders saved = orderRepository.save(order);
        return toResponse(saved);
    }
    
 
    // 3.2 Obține o comandă după ID
    public OrderResponse getById(Long id) {
        Orders order = orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));
        return toResponse(order);
    }

    // 3.3 Obtinere lista comenzilor (filtrare după status, paginare, sortare)
    public PageResponse<OrderResponse> getAll(Status status, Pageable pageable) {
        validateSort(pageable.getSort());

        Page<Orders> page = (status != null)
            ? orderRepository.findByStatus(status, pageable)
            : orderRepository.findAll(pageable);

        return PageResponse.from(page.map(this::toResponse));
    }

    private void validateSort(Sort sort) {
        for (Sort.Order o : sort) {
            if (!ALLOWED_SORT_FIELDS.contains(o.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Sorting is allowed only by: " + ALLOWED_SORT_FIELDS);
            }
        }
    
    }
    // 3.4 Actualizare status comandă
    @Transactional
    public OrderResponse updateStatus(Long id, Orders.Status newStatus) throws InvalidStatusTransitionException {
        Orders order = orderRepository.findById(id)
            .orElseThrow(() -> new OrderNotFoundException(id));

        if (order.getStatus() == newStatus) {
            return toResponse(order);
        }

        if (!order.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(order.getStatus(), newStatus);
        }

        order.setStatus(newStatus);
        order.setUpdatedAt(java.time.LocalDateTime.now());

        return toResponse(orderRepository.save(order));
    }

    //3.5 Obține suma totală a comenzilor cu un anumit status
    @Transactional(readOnly = true)
    public BigDecimal getTotalByStatus(Status status) {
        BigDecimal total = orderRepository.sumAmountByStatus(status);
        return total != null ? total : BigDecimal.ZERO;
    }

    // Suplimentar: stergerea unei comenzi după ID
    @Transactional
    public void delete(Long id) {
        if (!orderRepository.existsById(id)) {
            throw new OrderNotFoundException(id);
        }
        orderRepository.deleteById(id);
    }
}
