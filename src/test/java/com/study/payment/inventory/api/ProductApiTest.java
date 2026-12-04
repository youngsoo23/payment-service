package com.study.payment.inventory.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.study.payment.support.IntegrationTest;
import com.study.payment.support.ProductFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class ProductApiTest {

	@Autowired
	MockMvc mockMvc;

	@Autowired
	ProductFixture products;

	@Test
	void returnsProductWithAvailableStock() throws Exception {
		long productId = products.create(10_000, 5);

		mockMvc.perform(get("/api/products/{id}", productId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(productId))
			.andExpect(jsonPath("$.price").value(10_000))
			.andExpect(jsonPath("$.availableStock").value(5));
	}

	@Test
	void returnsNotFoundForUnknownProduct() throws Exception {
		mockMvc.perform(get("/api/products/{id}", Long.MAX_VALUE))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
	}

	@Test
	void seedsLimitedProduct() throws Exception {
		mockMvc.perform(get("/api/products/{id}", 1))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.price").value(10_000))
			.andExpect(jsonPath("$.availableStock").value(1_000));
	}

}
