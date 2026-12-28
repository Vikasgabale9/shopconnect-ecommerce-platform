package com.commerceflow.order.service;

import com.commerceflow.order.domain.CustomerOrder;
import com.commerceflow.order.domain.OrderStatus;
import com.commerceflow.order.exception.OrderNotFoundException;
import com.commerceflow.order.repository.OrderRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderWorkflowService {
    private final OrderRepository orders;

    public OrderWorkflowService(OrderRepository orders) { this.orders = orders; }

    @Transactional
    public void inventoryReserved(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.INVENTORY_RESERVED) return;
        order.markInventoryReserved();
    }

    @Transactional
    public void inventoryRejected(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.INVENTORY_REJECTED) return;
        order.markInventoryRejected();
    }

    @Transactional
    public void requestInventoryCommit(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.CONFIRMED) return;
        if (order.getStatus() != OrderStatus.INVENTORY_RESERVED && order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Payment success is not valid while order is " + order.getStatus());
        }
    }

    @Transactional
    public void requestInventoryRelease(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.PAYMENT_FAILED) return;
        if (order.getStatus() != OrderStatus.INVENTORY_RESERVED && order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Payment failure is not valid while order is " + order.getStatus());
        }
    }

    @Transactional
    public void inventoryCommitted(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.CONFIRMED) return;
        order.markConfirmed();
    }

    @Transactional
    public void inventoryReleased(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.PAYMENT_FAILED) return;
        order.markPaymentFailed();
    }

    @Transactional
    public void inventoryCommitFailed(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.FULFILLMENT_FAILED) return;
        order.markFulfillmentFailed();
    }

    @Transactional
    public void inventoryReleaseFailed(UUID orderId) {
        CustomerOrder order = get(orderId);
        if (order.getStatus() == OrderStatus.COMPENSATION_REQUIRED) return;
        order.markCompensationRequired();
    }

    private CustomerOrder get(UUID orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
    }
}
