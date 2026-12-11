package com.ecommerce.product_service.service;

import com.ecommerce.product_service.dto.ProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;

import java.util.List;

public interface ProductService {

    List<ProductResponse> getAllProducts();

    ProductResponse getById(String id);

    ProductResponse create(ProductRequest request);

    ProductResponse update(String id, ProductRequest request);

    ProductResponse delete(String id);
}
