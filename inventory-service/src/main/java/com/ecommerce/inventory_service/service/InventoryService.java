package com.ecommerce.inventory_service.service;

import com.ecommerce.inventory_service.dto.InventoryRequest;
import com.ecommerce.inventory_service.dto.InventoryResponse;

import java.util.List;

public interface InventoryService {

	List<InventoryResponse> getAllInventory();
	
	InventoryResponse getById(Long id);
	
	boolean isInStock(String sku, Integer quantity);

	InventoryResponse create(InventoryRequest request);
	
    InventoryResponse update(Long id, InventoryRequest request);
    
    InventoryResponse delete(Long id);
    
    InventoryResponse reduceStock(String sku, Integer quantity);
}
