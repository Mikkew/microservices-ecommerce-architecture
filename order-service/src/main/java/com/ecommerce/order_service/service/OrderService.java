package com.ecommerce.order_service.service;

import java.util.List;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.model.OrderStatus;

public interface OrderService {
	
	List<OrderResponse> getAllOrders();
	
	List<OrderResponse> getOrdersByUserId(String userId);
	
	OrderResponse getById(Long id);
	
	OrderResponse placeOrder(OrderRequest request, String userId);
	
	void updateOrderStatus(String orderNumber, OrderStatus newStatus);
	
    OrderResponse deleteOrder(Long id);                          
}
