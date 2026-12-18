package com.ecommerce.inventory_service.service.impl;

import java.util.List;

import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.inventory_service.dto.InventoryRequest;
import com.ecommerce.inventory_service.dto.InventoryResponse;
import com.ecommerce.inventory_service.exception.ResourceNotFoundException;
import com.ecommerce.inventory_service.mapper.InventoryMapper;
import com.ecommerce.inventory_service.model.Inventory;
import com.ecommerce.inventory_service.repository.InventoryRepository;
import com.ecommerce.inventory_service.service.InventoryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@RefreshScope
public class InventoryServiceImpl implements InventoryService {
	
	private final InventoryRepository repository;
	private final InventoryMapper mapper;
	
	private boolean allowBackorders;

	@Override
	@Transactional(readOnly = true)
	public List<InventoryResponse> getAllInventory() {
		return repository.findAll().stream()
				.map(mapper::toResponse)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public InventoryResponse getById(Long id) {
		return mapper.toResponse(
				repository.findById(id).orElseThrow(
						() -> new ResourceNotFoundException("Inventario", "id", id)));
	}

	@Override
	@Transactional(readOnly = true)
	public boolean isInStock(String sku, Integer quantity) {
		if (allowBackorders) {
			log.warn("MODO BACKORDER ACTIVO: Autorizando stock para SKU: {}", sku);
			return true;
		}
		
		return repository.findBySku(sku)
				.map(inventory -> inventory.getQuantity() >= quantity)
				.orElse(false);
	}

	@Override
	@Transactional
	public InventoryResponse create(InventoryRequest request) {
		if(repository.existsBySku(request.sku())) {
			throw new RuntimeException("El inventario para el SKU " + request.sku() + " ya existe");			
		}
		
		final Inventory saved = repository.save(mapper.toModel(request));
		log.info("Inventario creado para el SKU: {}", saved.getSku());
		
		return mapper.toResponse(saved);
	}

	@Override
	@Transactional
	public InventoryResponse update(Long id, InventoryRequest request) {
		Inventory inventory = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventario", "id", id));
		mapper.updateInventoryFromRequest(request, inventory);
        
        final Inventory updated = repository.save(inventory);
        
        log.info("Inventario actualizado para el ID: {}", id);
        
		return mapper.toResponse(updated);
	}

	@Override
	@Transactional
	public InventoryResponse delete(Long id) {
		final Inventory inventory = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventario", "id", id));
		repository.delete(inventory);
		log.info("Inventario eliminado con ID: {}", id);
		return mapper.toResponse(inventory);
	}

	@Override
	@Transactional
	public InventoryResponse reduceStock(String sku, Integer quantity) {
		Inventory inventory = repository.findBySku(sku).orElseThrow(() -> new RuntimeException("Producto no encontrado: " + sku));
		
		if (inventory.getQuantity() < quantity) {
			throw new RuntimeException("Stock insuficiente para: " + sku);
		}
		
		inventory.setQuantity(inventory.getQuantity() - quantity);
		inventory = repository.save(inventory);
		
		return mapper.toResponse(inventory);
	}

}
