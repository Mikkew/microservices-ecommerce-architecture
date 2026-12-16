package com.ecommerce.inventory_service.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.springframework.stereotype.Component;

import com.ecommerce.inventory_service.dto.InventoryRequest;
import com.ecommerce.inventory_service.dto.InventoryResponse;
import com.ecommerce.inventory_service.model.Inventory;

@Component
@Mapper(componentModel = "spring")
public interface InventoryMapper {

	@Mapping(target = "id", ignore = true)
	Inventory toModel(InventoryRequest request);
    
    @Mapping(target = "inStock", expression = "java(inventory.getQuantity() > 0)")
    InventoryResponse toResponse(Inventory inventory);
    
    @Mapping(target = "id", ignore = true)
    void updateInventoryFromRequest(InventoryRequest request,  @MappingTarget Inventory inventory);
}
