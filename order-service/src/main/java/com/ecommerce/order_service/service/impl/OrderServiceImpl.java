package com.ecommerce.order_service.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.reactive.function.client.WebClient;

//import com.ecommerce.order_service.dto.OrderLineItemsRequest;
import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.event.OrderItemEvent;
import com.ecommerce.order_service.event.OrderPlacedEvent;
import com.ecommerce.order_service.exception.ResourceNotFoundException;
import com.ecommerce.order_service.mapper.OrderMapper;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderLineItems;
import com.ecommerce.order_service.model.OrderStatus;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;
//import com.ecommerce.order_service.service.client.InventoryClient;

//import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
//import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
//import tools.jackson.databind.JsonNode;

import static com.ecommerce.order_service.config.RabbitMQConfig.EXCHANGE_NAME;

@Slf4j
@Service
@RequiredArgsConstructor
@RefreshScope
public class OrderServiceImpl implements OrderService {
	
	private final OrderRepository repository;
	private final OrderMapper mapper;
//	private final WebClient.Builder webClientBuilder;
//	private final InventoryClient inventoryClient;
	private final RabbitTemplate rabbitTemplate;
	
	@Value("${order.enabled:true}")
	private boolean ordersEnabled;

	@Override
	@Transactional(readOnly = true)
	public List<OrderResponse> getAllOrders() {
		return repository.findAll().stream()
				.map(mapper::toOrderResponse)
				.toList();
	}
	
	@Override
	@Transactional(readOnly = true)
	public List<OrderResponse> getOrdersByUserId(String userId) {
		return repository.findByUserId(userId).stream()
				.map(mapper::toOrderResponse)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public OrderResponse getById(Long id) {
		return mapper.toOrderResponse(repository.findById(id).orElseThrow(
				() -> new ResourceNotFoundException("Orden", "id", id)));
	}

	@Override
	@Transactional
//	@CircuitBreaker(name = "inventory", fallbackMethod="fallbackMethod")
//	@Retry(name = "inventory")
	public OrderResponse placeOrder(OrderRequest request, String userId) {
		if(!ordersEnabled) {
			log.warn("Pedido rechazado: Servicio deshabilidado por configuración.");
			throw new RuntimeException("El servicio de pedidos está actualmente en mantenimiento. Intente más tarde");
		}
		
		log.info("Colocando nueva orden...");
		
//		for(OrderLineItemsRequest item: request.orderLineItemsList()) {
//			String sku = item.sku();
//			Integer quantity = item.quantity();
//			
//			
//			try {
////				JsonNode stock = webClientBuilder.build().put()
////					.uri("http://localhost:8081/api/v1/inventory/reduce/" + sku, 
////							uriBuilder -> uriBuilder.queryParam("quantity", quantity).build())
////					.retrieve()
////					.bodyToMono(JsonNode.class)
////					.block();
////				JsonNode stock = inventoryClient.reduceStock(sku, quantity);
//				
//				log.info("El stock del sku {} es {}", sku, stock.path("quantity").asInt());
//			} catch(Exception ex) {
//				log.error("Error al reducir stock para el producto {}: {}", sku,  ex.getMessage() );
//				throw new IllegalArgumentException("No se pudo procesar la orden: Stock insuficiente o error de inventario");
//			}
//		}
		
		
		 // Mapeo manual de items para asegurar la lista
        final List<OrderLineItems> orderLineItems = request.orderLineItemsList()
                .stream()
                .map(mapper::toOrderLineItems)
                .toList();
        
        final Order order = Order.builder()
        		.orderNumber(UUID.randomUUID().toString())
        		.status(OrderStatus.PLACED)
        		.orderLineItemsList(orderLineItems)
        		.userId(userId)
        		.build();
        
        // Guardamos y capturamos la entidad persistida
        Order saved = repository.save(order);
        log.info("Orden guardada con éxito. ID: {}", saved.getId());
        
        final List<OrderItemEvent> orderItems = order.getOrderLineItemsList().stream()
        		.map(item -> OrderItemEvent.builder()
        				.sku(item.getSku())
        				.price(item.getPrice().toString())
        				.quantity(item.getQuantity())
        				.subtotal(item.getSubtotal().toString())
        				.build())
        		.toList();
        
        final OrderPlacedEvent event = OrderPlacedEvent.builder()
        		.orderNumber(saved.getOrderNumber())
        		.email(request.email())
        		.items(orderItems)
        		.total(saved.getTotal().toString())
        		.build();
        
        rabbitTemplate.convertAndSend(EXCHANGE_NAME, "order.placed", event);
        
		return mapper.toOrderResponse(saved);
	}
	
	@Override
	@Transactional
	public void updateOrderStatus(String orderNumber, OrderStatus newStatus) {
		log.info("🔄 Actualizando base de datos: Orden {} -> {}", orderNumber, newStatus);
		
		repository.findByOrderNumber(orderNumber).ifPresentOrElse(
				order -> {
					order.setStatus(newStatus);
					repository.save(order);
					log.info("✅ Estado actualizado en DB para la orden: {}", orderNumber);
				},
				() -> log.error("❌ No se encontró la orden {} para actualizar", orderNumber));
	}

	@Override
	@Transactional
	public OrderResponse deleteOrder(Long id) {
		final Order order = repository.findById(id).orElseThrow(
				() -> new ResourceNotFoundException("Orden", "id", id));
		repository.delete(order);
		return mapper.toOrderResponse(order);
	}
	
	public OrderResponse fallbackMethod(OrderRequest request, String userId, Throwable throwable) {
        log.error("🛑 Circuit Breaker activado. Causa: {}", throwable.getMessage());
        throw new RuntimeException("El Servicio de Inventario no responde. Por favor, intente más tarde.");
	}

}
