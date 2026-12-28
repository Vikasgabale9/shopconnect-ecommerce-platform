package com.commerceflow.inventory.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);
    private final InventoryService inventoryService;

    public ReservationExpiryJob(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Scheduled(fixedDelayString = "${commerceflow.inventory.reservation-expiry-scan-ms:15000}")
    public void expireDueReservations() {
        int count = inventoryService.expireDueReservations();
        if (count > 0) log.info("Expired {} inventory reservation(s)", count);
    }
}
