package com.interview.order.client;

import com.interview.order.web.InventoryReservationRequest;
import com.interview.order.web.InventoryResponse;
import com.interview.platform.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "inventory-service", path = "/api/inventory/internal")
public interface InventoryClient {

    @PostMapping("/reserve")
    ApiResponse<InventoryResponse> reserve(@RequestBody InventoryReservationRequest request);

    @PostMapping("/release")
    ApiResponse<InventoryResponse> release(@RequestBody InventoryReservationRequest request);
}
