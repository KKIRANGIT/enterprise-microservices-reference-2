package com.interview.inventory.service;

import com.interview.inventory.domain.InventoryItem;
import com.interview.inventory.repository.InventoryItemRepository;
import com.interview.inventory.web.InventoryReservationRequest;
import com.interview.inventory.web.InventoryResponse;
import com.interview.platform.common.exception.BusinessException;
import com.interview.platform.common.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final InventoryItemRepository repository;

    public InventoryService(InventoryItemRepository repository) {
        this.repository = repository;
    }

    public InventoryResponse getBySku(String sku) {
        InventoryItem item = repository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for sku: " + sku));
        return new InventoryResponse(item.getSku(), item.getAvailableQuantity());
    }

    @Transactional
    public InventoryResponse reserve(InventoryReservationRequest request) {
        InventoryItem item = repository.findBySku(request.sku())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for sku: " + request.sku()));

        if (item.getAvailableQuantity() < request.quantity()) {
            throw new BusinessException("Insufficient inventory for sku: " + request.sku());
        }

        item.setAvailableQuantity(item.getAvailableQuantity() - request.quantity());
        return new InventoryResponse(item.getSku(), item.getAvailableQuantity());
    }

    @Transactional
    public InventoryResponse release(InventoryReservationRequest request) {
        InventoryItem item = repository.findBySku(request.sku())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for sku: " + request.sku()));
        item.setAvailableQuantity(item.getAvailableQuantity() + request.quantity());
        return new InventoryResponse(item.getSku(), item.getAvailableQuantity());
    }
}
