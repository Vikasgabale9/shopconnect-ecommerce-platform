package com.commerceflow.events;

public final class EventTypes {
    private EventTypes() {}

    public static final String ORDER_CREATED = "OrderCreated";
    public static final String INVENTORY_RESERVED = "InventoryReserved";
    public static final String INVENTORY_REJECTED = "InventoryRejected";
    public static final String PAYMENT_SUCCEEDED = "PaymentSucceeded";
    public static final String PAYMENT_FAILED = "PaymentFailed";
    public static final String INVENTORY_COMMITTED = "InventoryCommitted";
    public static final String INVENTORY_RELEASED = "InventoryReleased";
    public static final String INVENTORY_COMMIT_REQUESTED = "InventoryCommitRequested";
    public static final String INVENTORY_RELEASE_REQUESTED = "InventoryReleaseRequested";
    public static final String INVENTORY_COMMIT_FAILED = "InventoryCommitFailed";
    public static final String INVENTORY_RELEASE_FAILED = "InventoryReleaseFailed";
}
