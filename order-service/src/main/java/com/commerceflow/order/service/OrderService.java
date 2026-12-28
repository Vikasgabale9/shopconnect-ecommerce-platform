package com.commerceflow.order.service;

import com.commerceflow.order.catalogue.CatalogueClient;
import com.commerceflow.order.catalogue.CatalogueProduct;
import com.commerceflow.order.domain.*;
import com.commerceflow.order.dto.*;
import com.commerceflow.order.exception.OrderNotFoundException;
import com.commerceflow.order.repository.OrderRepository;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private final CatalogueClient catalogueClient;
    private final OrderRepository orders;
    private final OrderPersistenceService persistence;

    public OrderService(CatalogueClient catalogueClient, OrderRepository orders,
                        OrderPersistenceService persistence) {
        this.catalogueClient = catalogueClient;
        this.orders = orders;
        this.persistence = persistence;
    }

    public OrderResponse create(CreateOrderRequest request, UUID authenticatedCustomerId) {
        if (!request.customerId().equals(authenticatedCustomerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "customerId must match the authenticated account");
        }
        List<CatalogueProduct> catalogueProducts = request.items().stream()
                .map(item -> catalogueClient.getActiveProduct(item.productId()))
                .toList();
        return persistence.persistOrder(request, catalogueProducts);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID id, UUID authenticatedCustomerId, boolean admin) {
        CustomerOrder order = orders.findDetailedById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        if (!admin && !order.getCustomerId().equals(authenticatedCustomerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> list(OrderStatus status, Pageable pageable,
                                    UUID authenticatedCustomerId, boolean admin) {
        Page<CustomerOrder> result = admin
                ? orders.findByStatusWithItems(status, pageable)
                : orders.findByCustomerIdAndStatusWithItems(authenticatedCustomerId, status, pageable);
        return result.map(OrderResponse::from);
    }

    @Transactional
    public OrderResponse cancel(UUID id, UUID authenticatedCustomerId, boolean admin) {
        CustomerOrder order = orders.findDetailedById(id)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        if (!admin && !order.getCustomerId().equals(authenticatedCustomerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
        }
        order.cancel();
        return OrderResponse.from(order);
    }
}
