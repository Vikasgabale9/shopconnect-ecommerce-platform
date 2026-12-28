package com.commerceflow.inventory.controller;

import com.commerceflow.inventory.dto.*;
import com.commerceflow.inventory.service.InventoryService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) { this.service = service; }

    @PostMapping("/stock")
    @ResponseStatus(HttpStatus.CREATED)
    public StockResponse createStock(@Valid @RequestBody CreateStockRequest request) {
        return service.createStock(request);
    }

    @GetMapping("/stock/{productId}")
    public StockResponse getStock(@PathVariable UUID productId) {
        return service.getStock(productId);
    }

    @PostMapping("/stock/{productId}/adjust")
    public StockResponse adjust(@PathVariable UUID productId, @Valid @RequestBody AdjustStockRequest request) {
        return service.adjustStock(productId, request.delta());
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(@Valid @RequestBody ReserveStockRequest request) {
        return service.reserve(request);
    }

    @GetMapping("/reservations/{id}")
    public ReservationResponse getReservation(@PathVariable UUID id) {
        return service.getReservation(id);
    }

    @PostMapping("/reservations/{id}/commit")
    public ReservationResponse commit(@PathVariable UUID id) {
        return service.commit(id);
    }

    @PostMapping("/reservations/{id}/release")
    public ReservationResponse release(@PathVariable UUID id) {
        return service.release(id);
    }
}
