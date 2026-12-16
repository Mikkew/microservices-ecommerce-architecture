package com.ecommerce.order_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import com.ecommerce.order_service.service.client.InventoryClient;

@Configuration
public class WebClientConfig {

	@Bean
	public WebClient webClientBuilder() {
		return WebClient.builder()
				.baseUrl("http://localhost:8081")
				.build();
	}
	
	@Bean
	public InventoryClient inventoryClient(WebClient webClient) {
		HttpServiceProxyFactory factory = HttpServiceProxyFactory
				.builderFor(WebClientAdapter.create(webClient)).build();
		return factory.createClient(InventoryClient.class);
	}
}
