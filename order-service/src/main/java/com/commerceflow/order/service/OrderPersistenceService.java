package com.commerceflow.order.service;

import com.commerceflow.order.catalogue.CatalogueProduct;
import com.commerceflow.order.domain.CustomerOrder;
import com.commerceflow.order.domain.OrderItem;
import com.commerceflow.order.dto.CreateOrderItemRequest;
import com.commerceflow.order.dto.CreateOrderRequest;
import com.commerceflow.order.dto.OrderResponse;
import com.commerceflow.order.exception.InvalidOrderException;
import com.commerceflow.order.repository.OrderRepository;
import com.commerceflow.order.messaging.OrderEventPublisher;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderPersistenceService {
    private final OrderRepository orders;
    private final OrderEventPublisher eventPublisher;

    public OrderPersistenceService(OrderRepository orders, OrderEventPublisher eventPublisher) {
        this.orders = orders; this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse persistOrder(CreateOrderRequest request, List<CatalogueProduct> products) {
        CustomerOrder order = new CustomerOrder(request.customerId(), "INR");
        for (int i = 0; i < request.items().size(); i++) {
            CreateOrderItemRequest requested = request.items().get(i);
            CatalogueProduct product = products.get(i);
            if (!product.id().equals(requested.productId())) {
                throw new InvalidOrderException("Catalogue returned a mismatched product");
            }
            order.addItem(new OrderItem(product.id(), product.sku(), product.name(),
                    product.price(), requested.quantity()));
        }
        OrderResponse response = OrderResponse.from(orders.save(order));
        eventPublisher.publishOrderCreated(response);
        return response;
    }
}
