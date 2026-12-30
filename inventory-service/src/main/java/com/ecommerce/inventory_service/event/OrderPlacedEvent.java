package com.ecommerce.inventory_service.event;

import java.util.List;

public record OrderPlacedEvent(
		String orderNumber,
		String email,
		List<OrderItemEvent> items
) {
}
