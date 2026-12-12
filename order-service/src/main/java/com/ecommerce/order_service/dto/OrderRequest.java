package com.ecommerce.order_service.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record OrderRequest(
		
		@NotEmpty(message = "La orden debe contener al menos un item")
	    @Valid 
	    List<OrderLineItemsRequest> orderLineItemsDtoList
) {
}
