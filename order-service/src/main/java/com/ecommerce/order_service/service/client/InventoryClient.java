package com.ecommerce.order_service.service.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.PutExchange;

import tools.jackson.databind.JsonNode;

public interface InventoryClient {

	@PutExchange("/api/v1/inventory/reduce/{sku}")
	JsonNode reduceStock(@PathVariable String sku, @RequestParam Integer quantity);
}
