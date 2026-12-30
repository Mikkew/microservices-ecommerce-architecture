package com.ecommerce.notification_service.listener;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.ecommerce.notification_service.event.OrderPlacedEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventsListener {
	
	@RabbitListener(queues = "notification-queue")
	public void handleOrderPlacedEvent(OrderPlacedEvent event) {
		event.items().forEach(item -> {
			try {
				log.info("📧 Enviando correo de confirmación a: {}", event.email());
				
				log.info("✅ Correo enviado exitosamente para la orden {}", event.orderNumber());
			} catch (Exception ex) {
				log.error("❌ Error al enviar correo: {}", ex.getMessage());
			}
		});
	}
	
}
