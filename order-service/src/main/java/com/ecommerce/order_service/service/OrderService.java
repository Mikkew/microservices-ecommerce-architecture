package com.ecommerce.order_service.service;

import java.util.List;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;

public interface OrderService {
	
	List<OrderResponse> getAllOrders();
	
	OrderResponse getById(Long id);
	
	OrderResponse placeOrder(OrderRequest request);
	
    OrderResponse deleteOrder(Long id);                          
}
