package com.ecommerce.order_service.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;

public interface OrderService {
	
	List<OrderResponse> getAllOrders();
	
	List<OrderResponse> getOrdersByUserId(String userId);
	
	OrderResponse getById(Long id);
	
	OrderResponse placeOrder(OrderRequest request, String userId);
	
    OrderResponse deleteOrder(Long id);                          
}
