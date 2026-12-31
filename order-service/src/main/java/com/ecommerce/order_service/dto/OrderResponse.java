package com.ecommerce.order_service.dto;

import java.math.BigDecimal;
import java.util.List;

import com.ecommerce.order_service.model.OrderStatus;

import lombok.Builder;

@Builder
public record OrderResponse(
		Long id,
	    String orderNumber,
	    OrderStatus status,
	    List<OrderLineItemsResponse> orderLineItemsList,
	    BigDecimal total
) {
}
