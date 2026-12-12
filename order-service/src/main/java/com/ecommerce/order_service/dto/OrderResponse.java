package com.ecommerce.order_service.dto;

import java.util.List;

import lombok.Builder;

@Builder
public record OrderResponse(
		Long id,
	    String orderNumber,
	    List<OrderLineItemsRequest> orderLineItemsDtoList
) {
}
