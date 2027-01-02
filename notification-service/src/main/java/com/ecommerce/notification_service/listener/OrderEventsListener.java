package com.ecommerce.notification_service.listener;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import com.ecommerce.notification_service.event.OrderCancelledEvent;
import com.ecommerce.notification_service.event.OrderPlacedEvent;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@RabbitListener(queues = "notification-queue")
public class OrderEventsListener {
	
	private static final String FROM = "pedidos@ecommerce.com";
	private static final String CONFIRMATION_ORDEN_HTML = "templates/confirmacion-orden.html";
	private static final String CANCELLED_ORDEN_HTML = "templates/cancelacion-orden.html";
	private static final String ITEM_START = "<!-- ITEM_START -->";
	private static final String ITEM_END = "<!-- ITEM_END -->";
	
	private final JavaMailSender mailSender;
	
	@RabbitHandler
	public void handleOrderConfirmedEvent(OrderPlacedEvent event) {
		try {
			log.info("🔔 Pedido confirmado para la orden: {}", event.orderNumber());

			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
			helper.setFrom(FROM);
			helper.setTo(event.email());
			helper.setSubject("Confirmación de tu orden " + event.orderNumber());
			helper.setText(buildHtmlConfirmedEvent(event), true); // true = el contenido es HTML
			mailSender.send(message);

			log.info("✅ Correo enviado exitosamente para la orden {}", event.orderNumber());
		} catch (Exception ex) {
			log.error("❌ Error al enviar correo: {}", ex.getMessage(), ex);
		}
	}
	
	private String buildHtmlConfirmedEvent(OrderPlacedEvent event) throws IOException {
		final String template = new ClassPathResource(CONFIRMATION_ORDEN_HTML).getContentAsString(StandardCharsets.UTF_8);
		final int start = template.indexOf(ITEM_START);
		final int end = template.indexOf(ITEM_END);
		final String row = template.substring(start + ITEM_START.length(), end);
		
		final String rows = event.items().stream()
				.map(item -> row
						.replace("{{sku}}", escape(item.sku()))
						.replace("{{quantity}}", escape(item.quantity()))
						.replace("{{price}}", escape(item.price()))
						.replace("{{subtotal}}", escape(item.subtotal())))
				.collect(Collectors.joining());
		
		String header = template.substring(0, start)
				.replace("{{orderNumber}}", escape(event.orderNumber()));
		String footer = template.substring(end + ITEM_END.length())
				.replace("{{total}}", escape(event.total()))
				.replace("{{email}}", escape(event.email()));
		
		return header + rows + footer;
	}

	@RabbitHandler
	public void handleOrderCancelledEvent(OrderCancelledEvent event) {
		try {
			log.info("🔔 Pedido cancelado para la orden: {}", event.orderNumber());

			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
			helper.setFrom(FROM);
			helper.setTo(event.email());
			helper.setSubject("Tu orden " + event.orderNumber() + " fue cancelada");
			helper.setText(buildHtmlCancelledEvent(event), true); // true = el contenido es HTML
			mailSender.send(message);

			log.info("✅ Correo de cancelación enviado para la orden {}", event.orderNumber());
		} catch (Exception ex) {
			log.error("❌ Error al enviar correo de cancelación: {}", ex.getMessage(), ex);
		}
	}

	private String buildHtmlCancelledEvent(OrderCancelledEvent event) throws IOException {
		return new ClassPathResource(CANCELLED_ORDEN_HTML).getContentAsString(StandardCharsets.UTF_8)
				.replace("{{orderNumber}}", escape(event.orderNumber()))
				.replace("{{reason}}", escape(event.reason()))
				.replace("{{email}}", escape(event.email()));
	}
	
	private static String escape(Object value) {
		return HtmlUtils.htmlEscape(String.valueOf(value), StandardCharsets.UTF_8.name());
	}
	
}
