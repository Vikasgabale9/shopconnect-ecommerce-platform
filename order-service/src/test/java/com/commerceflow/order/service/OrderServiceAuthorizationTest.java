package com.commerceflow.order.service;

import com.commerceflow.order.catalogue.CatalogueClient;
import com.commerceflow.order.dto.CreateOrderRequest;
import com.commerceflow.order.exception.OrderNotFoundException;
import com.commerceflow.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceAuthorizationTest {
    @Test
    void customerCannotCreateOrderForAnotherCustomer() {
        CatalogueClient catalogue = mock(CatalogueClient.class);
        OrderRepository repository = mock(OrderRepository.class);
        OrderPersistenceService persistence = mock(OrderPersistenceService.class);
        OrderService service = new OrderService(catalogue, repository, persistence);
        UUID tokenCustomer = UUID.randomUUID();
        CreateOrderRequest request = new CreateOrderRequest(UUID.randomUUID(), List.of());

        assertThrows(ResponseStatusException.class, () -> service.create(request, tokenCustomer));
        verifyNoInteractions(catalogue, persistence);
    }

    @Test
    void missingOrderIsNotFoundForCustomerAndAdmin() {
        CatalogueClient catalogue = mock(CatalogueClient.class);
        OrderRepository repository = mock(OrderRepository.class);
        OrderPersistenceService persistence = mock(OrderPersistenceService.class);
        OrderService service = new OrderService(catalogue, repository, persistence);
        UUID orderId = UUID.randomUUID();
        when(repository.findDetailedById(orderId)).thenReturn(java.util.Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> service.get(orderId, UUID.randomUUID(), false));
        assertThrows(OrderNotFoundException.class, () -> service.get(orderId, UUID.randomUUID(), true));
    }
}
