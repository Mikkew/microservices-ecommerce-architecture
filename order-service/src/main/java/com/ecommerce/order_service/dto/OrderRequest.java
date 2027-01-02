package com.ecommerce.order_service.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

public record OrderRequest(
		
		@NotEmpty(message = "La orden debe contener al menos un item")
	    List<@Valid OrderLineItemsRequest> orderLineItemsList,
	    
	    @NotBlank(message = "El email es requerido")
		@Email(message = "El formato del email no es válido")
	    String email
) {
}
