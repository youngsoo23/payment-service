package com.study.payment.inventory.application;

import com.study.payment.common.error.BusinessException;
import com.study.payment.common.error.ErrorCode;
import com.study.payment.inventory.domain.Product;
import com.study.payment.inventory.domain.Stock;
import com.study.payment.inventory.domain.StockReservation;
import com.study.payment.inventory.infra.ProductRepository;
import com.study.payment.inventory.infra.StockRepository;
import com.study.payment.inventory.infra.StockReservationRepository;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class InventoryService implements InventoryApi {

	private final ProductRepository productRepository;
	private final StockRepository stockRepository;
	private final StockReservationRepository reservationRepository;
	private final Clock clock;
	private final Duration reservationTtl;

	InventoryService(ProductRepository productRepository, StockRepository stockRepository,
			StockReservationRepository reservationRepository, Clock clock,
			@Value("${inventory.reservation-ttl}") Duration reservationTtl) {
		this.productRepository = productRepository;
		this.stockRepository = stockRepository;
		this.reservationRepository = reservationRepository;
		this.clock = clock;
		this.reservationTtl = reservationTtl;
	}

	@Override
	@Transactional(readOnly = true)
	public ProductInfo getProduct(long productId) {
		Product product = findProduct(productId);
		return new ProductInfo(product.getId(), product.getName(), product.getPrice());
	}

	@Override
	@Transactional(readOnly = true)
	public ProductStockInfo getProductStock(long productId) {
		Product product = findProduct(productId);
		Stock stock = findStock(productId);
		return new ProductStockInfo(product.getId(), product.getName(), product.getPrice(), stock.getAvailable());
	}

	@Override
	public void reserve(long orderId, long productId, int quantity) {
		findStock(productId).reserve(quantity);
		reservationRepository.save(new StockReservation(orderId, quantity, clock.instant().plus(reservationTtl)));
	}

	@Override
	public void confirm(long orderId, long productId) {
		StockReservation reservation = findReservation(orderId);
		reservation.confirm();
		findStock(productId).confirm(reservation.getQuantity());
	}

	@Override
	public void release(long orderId, long productId) {
		StockReservation reservation = findReservation(orderId);
		reservation.release();
		findStock(productId).release(reservation.getQuantity());
	}

	private StockReservation findReservation(long orderId) {
		return reservationRepository.findByOrderId(orderId)
			.orElseThrow(() -> new IllegalStateException("no reservation for order " + orderId));
	}

	private Product findProduct(long productId) {
		return productRepository.findById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}

	private Stock findStock(long productId) {
		return stockRepository.findById(productId)
			.orElseThrow(() -> new BusinessException(ErrorCode.PRODUCT_NOT_FOUND));
	}

}
