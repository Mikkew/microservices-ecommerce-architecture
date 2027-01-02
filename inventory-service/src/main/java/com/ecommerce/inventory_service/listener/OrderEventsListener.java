package com.ecommerce.inventory_service.listener;

import com.ecommerce.inventory_service.event.OrderCancelledEvent;
import com.ecommerce.inventory_service.event.OrderPlacedEvent;
import com.ecommerce.inventory_service.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import static com.ecommerce.inventory_service.config.RabbitMQConfig.EXCHANGE_NAME;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventsListener {

	private final InventoryService inventoryService;
	private final RabbitTemplate rabbitTemplate;

	@RabbitListener(queues = "inventory-queue")
	public void handleOrderPlacedEvent(OrderPlacedEvent event) {
		log.info("Evento recibido en Inventario para Orden: {}", event.orderNumber());

		try {
			boolean allProductsInStock = event.items().stream()
					.allMatch(item -> inventoryService.isInStock(item.sku(), item.quantity()));
			
			if (!allProductsInStock) {
				cancelOrder(event, "Stock insuficiente en uno o más productos");
				return ;
			}
			
			event.items().forEach(item -> inventoryService.reduceStock(item.sku(), item.quantity()));
			
			rabbitTemplate.convertAndSend(EXCHANGE_NAME, "order.confirmed", event);

			log.info("Stock descontado para Orden número: {}", event.orderNumber());

		} catch (Exception ex) {
			log.error("Error inesperado: {}", ex.getMessage());
			cancelOrder(event, "Error técnico en el procesamiento de invenatario");
		}

	}
	
	private void cancelOrder(OrderPlacedEvent event, String reason) {
		final OrderCancelledEvent cancelledEvent = OrderCancelledEvent.builder()
				.orderNumber(event.orderNumber())
				.email(event.email())
				.reason(reason)
				.build();
		
		rabbitTemplate.convertAndSend(EXCHANGE_NAME, "order.cancelled", cancelledEvent);
	}

}
