package com.study.payment.order.application;

import com.study.payment.inventory.application.InventoryApi;
import com.study.payment.inventory.application.ProductInfo;
import com.study.payment.order.domain.Order;
import com.study.payment.order.infra.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	private final InventoryApi inventoryApi;

	OrderService(OrderRepository orderRepository, InventoryApi inventoryApi) {
		this.orderRepository = orderRepository;
		this.inventoryApi = inventoryApi;
	}

	/** 주문 저장과 재고 선점은 한 트랜잭션이다. 선점에 실패하면 주문도 롤백된다. */
	@Transactional
	public CreatedOrder create(long productId, int quantity) {
		ProductInfo product = inventoryApi.getProduct(productId);
		Order order = orderRepository.save(Order.create(productId, product.price(), quantity));
		inventoryApi.reserve(order.getId(), productId, quantity);
		return new CreatedOrder(order.getOrderNo(), order.getAmount());
	}

}
