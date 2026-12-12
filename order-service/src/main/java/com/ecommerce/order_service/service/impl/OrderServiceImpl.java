package com.ecommerce.order_service.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.exception.ResourceNotFoundException;
import com.ecommerce.order_service.mapper.OrderMapper;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderLineItems;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
	
	private final OrderRepository repository;
	private final OrderMapper mapper;

	@Override
	@Transactional(readOnly = true)
	public List<OrderResponse> getAllOrders() {
		return repository.findAll().stream()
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
	public OrderResponse placeOrder(OrderRequest request) {
		log.info("Colocando nueva orden...");
		
		 // Mapeo manual de items para asegurar la lista
        final List<OrderLineItems> orderLineItems = request.orderLineItemsDtoList()
                .stream()
                .map(mapper::toOrderLineItems)
                .toList();
        
        final Order order = Order.builder()
        		.orderNumber(UUID.randomUUID().toString())
        		.orderLineItemsList(orderLineItems)
        		.build();
        
        // Guardamos y capturamos la entidad persistida
        Order saved = repository.save(order);
        log.info("Orden guardada con éxito. ID: {}", saved.getId());
        
		return mapper.toOrderResponse(saved);
	}

	@Override
	public OrderResponse deleteOrder(Long id) {
		final Order order = repository.findById(id).orElseThrow(
				() -> new ResourceNotFoundException("Orden", "id", id));
		repository.delete(order);
		return mapper.toOrderResponse(order);
	}

}
