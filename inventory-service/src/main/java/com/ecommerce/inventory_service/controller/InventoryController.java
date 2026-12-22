package com.ecommerce.inventory_service.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder;

import com.ecommerce.inventory_service.dto.InventoryRequest;
import com.ecommerce.inventory_service.dto.InventoryResponse;
import com.ecommerce.inventory_service.service.InventoryService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

	private final InventoryService service;

	@GetMapping
	public ResponseEntity<List<InventoryResponse>> getAllInventories(HttpServletRequest request) {
		System.out.println("✅ Peticion atendida desde el puerto: " + request.getServerPort());
		return ResponseEntity.ok(service.getAllInventory());
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<InventoryResponse> getInventoryById(@PathVariable Long id) {
		return ResponseEntity.ok(service.getById(id));
	}
	
	@GetMapping("/sku/{sku}")
	public ResponseEntity<Boolean> isInStock(@PathVariable String sku, @RequestParam Integer quantity) {
		return ResponseEntity.ok(service.isInStock(sku, quantity));
	}
	
	@PostMapping
	public ResponseEntity<InventoryResponse> createInventory(@Valid @RequestBody InventoryRequest request) {
		final InventoryResponse response = service.create(request);
		final URI uri = MvcUriComponentsBuilder.fromController(getClass()).path("/{id}").buildAndExpand(response.id()).toUri();
		return ResponseEntity.created(uri).body(response);
	}
	
	@PutMapping("/{id}")
	public ResponseEntity<InventoryResponse> updateInventory(@PathVariable Long id, @Valid @RequestBody InventoryRequest request) {
		return ResponseEntity.accepted().body(service.update(id, request));
	}
	
	@PutMapping("/reduce/{sku}")
	public ResponseEntity<InventoryResponse> reduceInventory(@PathVariable String sku, @RequestParam Integer quantity) {
		return ResponseEntity.accepted().body(service.reduceStock(sku, quantity));
	}
	
	@DeleteMapping("/{id}")
	public ResponseEntity<InventoryResponse> deleteInventory(@PathVariable Long id) {
		return ResponseEntity.accepted().body(service.delete(id));
	}
}
