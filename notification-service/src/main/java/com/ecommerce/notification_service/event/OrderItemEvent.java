package com.ecommerce.notification_service.event;

public record OrderItemEvent(
		String sku,
		String price,
		Integer quantity,
		String subtotal
) {
}
