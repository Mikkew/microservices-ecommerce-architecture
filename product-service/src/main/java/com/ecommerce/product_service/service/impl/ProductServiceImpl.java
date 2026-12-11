package com.ecommerce.product_service.service.impl;

import com.ecommerce.product_service.dto.ProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.exception.ResourceNotFoundException;
import com.ecommerce.product_service.mapper.ProductMapper;
import com.ecommerce.product_service.model.Product;
import com.ecommerce.product_service.repository.ProductRepository;
import com.ecommerce.product_service.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

	private final ProductRepository repository;
	private final ProductMapper mapper;

	@Override
	public List<ProductResponse> getAllProducts() {
		return repository.findAll()
				.stream()
				.map(mapper::toProductResponse)
				.toList();
	}

	@Override
	public ProductResponse getById(String id) {
		return mapper.toProductResponse(
				repository.findById(id).orElseThrow(
						() -> new ResourceNotFoundException("Producto", "id", id)));
	}

	@Override
	public ProductResponse create(ProductRequest request) {
		final Product saved = repository.save(mapper.toProduct(request));
		log.info("Product {} guardado", saved.getName());
		return mapper.toProductResponse(saved);
	}

	@Override
	public ProductResponse update(String id, ProductRequest request) {
		final Product product = repository.findById(id)
				.orElseThrow(
						() -> new ResourceNotFoundException("Producto", "id", id));
		mapper.updateProductFromRequest(request, product);
		final Product updatedProduct = repository.save(product);
		log.info("Product {} actualizado", updatedProduct.getName());
		return mapper.toProductResponse(updatedProduct);
	}

	@Override
	public ProductResponse delete(String id) {
		final Product product = repository.findById(id)
				.orElseThrow(
						() -> new ResourceNotFoundException("Producto", "id", id));
		repository.delete(product);
		log.info("Product con el id:{} fue eliminado", id);
		return mapper.toProductResponse(product);
	}
}
