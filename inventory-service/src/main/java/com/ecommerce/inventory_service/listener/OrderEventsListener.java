package com.ecommerce.inventory_service.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.ecommerce.inventory_service.event.OrderPlacedEvent;
import com.ecommerce.inventory_service.service.InventoryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventsListener {
	
	private final InventoryService inventoryService;
	
	@RabbitListener(queues = "inventory-queue")
	public void handleOrderPlacedEvent(OrderPlacedEvent event) {
		event.items().forEach(item -> {
			try {
				inventoryService.reduceStock(item.sku(), item.quantity());
				log.info("Stock descontado para SKU: {} - Cantidad: {}", item.sku(), item.quantity());
			} catch (Exception ex) {
				log.error("Error al descontar stock para SKU {}: {}", item.sku(), ex.getMessage());
			}
		});
	}
	
}
