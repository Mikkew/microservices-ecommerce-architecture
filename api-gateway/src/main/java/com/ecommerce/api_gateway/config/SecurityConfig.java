package com.ecommerce.api_gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import com.ecommerce.api_gateway.enums.Role;

import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

	private static final String PRODUCT_PATH = "/api/v1/product/**";
	private static final String INVENTORY_PATH = "/api/v1/inventory/**";
	private static final String ORDER_PATH = "/api/v1/order/**";

	private static final String REALM_ACCESS_CLAIM = "realm_access";
	private static final String ROLES_KEY = "roles";
	private static final String ROLE_PREFIX = "ROLE_";

	@Bean
	public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
		return http
				// La API se autentica con Bearer token, no con cookies de sesión
				.csrf(ServerHttpSecurity.CsrfSpec::disable)
				// Las reglas se evalúan en orden: gana la primera que coincide
				.authorizeExchange(exchanges -> exchanges
						// Catálogo e inventario: lectura pública, escritura solo ADMIN
						.pathMatchers(HttpMethod.GET, PRODUCT_PATH, INVENTORY_PATH).permitAll()
						.pathMatchers(PRODUCT_PATH, INVENTORY_PATH).hasRole(Role.ADMIN.name())
						// Órdenes
						.pathMatchers(HttpMethod.GET, ORDER_PATH).hasAnyRole(Role.ADMIN.name(), Role.USER.name())
						.pathMatchers(HttpMethod.POST, ORDER_PATH).hasRole(Role.USER.name())
						.pathMatchers(HttpMethod.PUT, ORDER_PATH).hasRole(Role.ADMIN.name())
						.pathMatchers(HttpMethod.DELETE, ORDER_PATH).hasRole(Role.ADMIN.name())
						.anyExchange().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakJwtConverter())))
				.build();
	}

	private ReactiveJwtAuthenticationConverter keycloakJwtConverter() {
		ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(realmRoles(jwt)));
		return converter;
	}

	/** Convierte los roles de realm de Keycloak ({@code realm_access.roles}) en authorities. */
	private List<GrantedAuthority> realmRoles(Jwt jwt) {
		Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS_CLAIM);

		if (realmAccess == null || !(realmAccess.get(ROLES_KEY) instanceof Collection<?> roles)) {
			return List.of();
		}

		return roles.stream()
				.<GrantedAuthority>map(role -> new SimpleGrantedAuthority(ROLE_PREFIX + role))
				.toList();
	}
}
