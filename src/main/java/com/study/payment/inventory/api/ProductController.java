package com.study.payment.inventory.api;

import com.study.payment.inventory.application.InventoryApi;
import com.study.payment.inventory.application.ProductStockInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {

	private final InventoryApi inventoryApi;

	ProductController(InventoryApi inventoryApi) {
		this.inventoryApi = inventoryApi;
	}

	@GetMapping("/{id}")
	ProductStockInfo get(@PathVariable long id) {
		return inventoryApi.getProductStock(id);
	}

}
