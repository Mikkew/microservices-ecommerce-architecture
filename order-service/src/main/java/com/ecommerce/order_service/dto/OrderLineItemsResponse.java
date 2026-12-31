package com.ecommerce.order_service.dto;

import java.math.BigDecimal;

import lombok.Builder;

@Builder
public record OrderLineItemsResponse(
		Long id,
	    String sku,
	    BigDecimal price,
	    Integer quantity,
	    BigDecimal subtotal
) {
}
