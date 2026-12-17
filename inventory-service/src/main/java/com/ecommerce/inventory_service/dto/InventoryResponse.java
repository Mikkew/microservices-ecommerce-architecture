package com.ecommerce.inventory_service.dto;

import lombok.Builder;

@Builder
public record InventoryResponse(
		Long id,
		String sku,
		Integer quantity,
		boolean inStock
) {
}
