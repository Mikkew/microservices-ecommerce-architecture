package com.ecommerce.order_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;

import com.ecommerce.order_service.dto.OrderLineItemsRequest;
import com.ecommerce.order_service.dto.OrderLineItemsResponse;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderLineItems;

@Component
@Mapper(componentModel = "spring")
public interface OrderMapper {

	// 1. De Request a Entidad
    // Mapeamos explícitamente la lista porque los nombres no coinciden
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "orderNumber", ignore = true)
	@Mapping(target = "userId", ignore = true)
	@Mapping(source = "orderLineItemsList", target = "orderLineItemsList")
    Order toOrder(OrderRequest request);
	
	// Método auxiliar (MapStruct lo usa automáticamente para convertir cada ítem de la lista)
    // Aquí NO hace falta @Mapping porque los campos (sku, price, quantity) se llaman igual.
	@Mapping(target = "id", ignore = true)
    OrderLineItems toOrderLineItems(OrderLineItemsRequest orderLineItemsRequest);


    // 2. De Entidad a Response
    // Mapeamos explícitamente la lista de vuelta
    @Mapping(source = "orderLineItemsList", target = "orderLineItemsList")
    OrderResponse toOrderResponse(Order order);

    // Método auxiliar para la respuesta
    // Aquí NO hace falta @Mapping porque los campos (id, sku, price, quantity) se llaman igual.
    OrderLineItemsResponse toOrderLineItemsResponse(OrderLineItems orderLineItems);
}
