package com.ecommerce.order_service.controller;

import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

	private final OrderService service;
	
	@GetMapping
	public ResponseEntity<List<OrderResponse>> getAllOrders(@AuthenticationPrincipal Jwt jwt) {
		// Un ADMIN ve todas las órdenes; el resto, solo las suyas
		final List<OrderResponse> orders = isAdmin(jwt)
				? service.getAllOrders()
				: service.getOrdersByUserId(jwt.getSubject());

		return ResponseEntity.ok(orders);
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
		return ResponseEntity.ok(service.getById(id));
	}
	
	@PostMapping
	public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request, 
													@AuthenticationPrincipal Jwt jwt) {
		final OrderResponse response = service.placeOrder(request, jwt.getSubject());
		final URI uri = MvcUriComponentsBuilder.fromController(getClass()).path("/{id}").buildAndExpand(response.id()).toUri();
		return ResponseEntity.created(uri).body(response);
	}
	
	@DeleteMapping("/{id}")
	public ResponseEntity<OrderResponse> deleteOrder(@PathVariable Long id) {
		return ResponseEntity.accepted().body(service.deleteOrder(id));
	}
	
	/** Busca el rol ADMIN en los roles de realm de Keycloak ({@code realm_access.roles}). */
	private boolean isAdmin(Jwt jwt) {
		final Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");

		if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
			log.info("El token no trae realm_access.roles. Claims: {}", jwt.getClaims().keySet());
			return false;
		}

		log.info("Roles de realm del token: {}", roles);
		// Acepta tanto "ADMIN" como "ROLE_ADMIN", sin distinguir mayúsculas
		return roles.stream()
				.map(String::valueOf)
				.anyMatch(role -> role.equalsIgnoreCase("ADMIN") || role.equalsIgnoreCase("ROLE_ADMIN"));
	}
}
