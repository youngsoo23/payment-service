package com.study.payment.support;

import com.study.payment.inventory.domain.Product;
import com.study.payment.inventory.domain.Stock;
import com.study.payment.inventory.infra.ProductRepository;
import com.study.payment.inventory.infra.StockRepository;
import org.springframework.boot.test.context.TestComponent;

/** 테스트마다 전용 상품을 만들어 시드 데이터와 분리한다. */
@TestComponent
public class ProductFixture {

	private final ProductRepository productRepository;
	private final StockRepository stockRepository;

	ProductFixture(ProductRepository productRepository, StockRepository stockRepository) {
		this.productRepository = productRepository;
		this.stockRepository = stockRepository;
	}

	public long create(long price, int stock) {
		long productId = productRepository.save(new Product("test", price)).getId();
		stockRepository.save(new Stock(productId, stock));
		return productId;
	}

}
