package com.example.orders.orders;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.orders.orders.Orders.Status;
import com.example.orders.orders.dto.CreateOrderRequest;
import com.example.orders.orders.dto.OrderResponse;
import com.example.orders.orders.dto.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrdersService ordersService;

    public OrderController(OrdersService ordersService) {
        this.ordersService = ordersService;
    }


    // 3.1. Creează o comandă nouă
    @Operation(summary = "Creează o comandă nouă")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Comanda a fost creată"),
        @ApiResponse(responseCode = "400", description = "Cererea este invalidă")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return ordersService.create(request);
    }

    //3.2 Obține o comandă după ID
    @Operation(summary = "Obține o comandă după ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Comanda a fost găsită"),
        @ApiResponse(responseCode = "400", description = "ID invalid"),
        @ApiResponse(responseCode = "404", description = "Comanda nu există")
    })
    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable @Positive Long id) {
        return ordersService.getById(id);
    }

    // 3.3 Obtinere lista comenzilor (filtrare după status, paginare, sortare)
    @Operation(summary = "Listează comenzile (filtrare după status, paginare, sortare)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista comenzilor a fost returnată"),
        @ApiResponse(responseCode = "400", description = "Parametri invalizi (status, paginare sau sortare)")
    })
    @GetMapping
    public PageResponse<OrderResponse> getAll(
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10000") @Min(1) @Max(10000) int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {

        return ordersService.getAll(status, PageRequest.of(page, size, parseSort(sort)));
    }

    private Sort parseSort(String sort) {
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        Sort.Direction direction = Sort.Direction.DESC;
        if (parts.length > 1) {
            try {
                direction = Sort.Direction.fromString(parts[1].trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Sort direction must be 'asc' or 'desc'");
            }
        }
        return Sort.by(direction, field);
    }

    // 3.4 Actualizare status comandă
    @Operation(summary = "Actualizează statusul unei comenzi")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statusul comenzii a fost actualizat"),
        @ApiResponse(responseCode = "400", description = "ID sau status invalid"),
        @ApiResponse(responseCode = "404", description = "Comanda nu există"),
        @ApiResponse(responseCode = "409", description = "Tranziție de status nepermisă")
    })
    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable @Positive Long id,
                                      @RequestParam Status status) {
        return ordersService.updateStatus(id, status);
    }

    // 3.5 Obține suma totală a comenzilor cu un anumit status  
    @Operation(summary = "Obține suma totală a comenzilor cu un anumit status (0 dacă nu există)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Suma totală a comenzilor cu statusul specificat"),
        @ApiResponse(responseCode = "400", description = "Status lipsă sau invalid")
    })
    @GetMapping("/total")
    public BigDecimal getTotal(@RequestParam String status) {
        return ordersService.getTotalByStatus(parseStatus(status));
    }

    private Status parseStatus(String value) {
        try {
            return Status.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid status '" + value + "'. Allowed: " + Arrays.toString(Status.values()));
        }
    }

    // Suplimentar: stergerea unei comenzi după ID
    @Operation(summary = "Șterge o comandă")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Comanda a fost ștearsă"),
        @ApiResponse(responseCode = "400", description = "ID invalid"),
        @ApiResponse(responseCode = "404", description = "Comanda nu există")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive Long id) {
        ordersService.delete(id);
    }

   
}