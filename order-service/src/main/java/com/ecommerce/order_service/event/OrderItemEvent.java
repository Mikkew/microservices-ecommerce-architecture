package com.ecommerce.order_service.event;

import lombok.Builder;

@Builder
public record OrderItemEvent(
		String sku,
		String price,
		Integer quantity,
		String subtotal
) {
}
