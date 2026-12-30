package com.ecommerce.order_service.event;

public record OrderItemEvent(
		String sku,
		String price,
		Integer quantity
) {
}
