package com.ecommerce.inventory_service.event;

public record OrderItemEvent(
		String sku,
		String price,
		Integer quantity
) {
}
