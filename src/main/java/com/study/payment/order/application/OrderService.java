package com.study.payment.order.application;

import com.study.payment.common.error.BusinessException;
import com.study.payment.common.error.ErrorCode;
import com.study.payment.inventory.application.InventoryApi;
import com.study.payment.inventory.application.ProductInfo;
import com.study.payment.order.domain.Order;
import com.study.payment.order.domain.OrderStatus;
import com.study.payment.order.infra.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService implements OrderApi {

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

	@Override
	@Transactional(readOnly = true)
	public OrderInfo getOrder(String orderNo) {
		Order order = orderRepository.findByOrderNo(orderNo)
			.orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));
		return new OrderInfo(order.getId(), order.getOrderNo(), order.getAmount(),
				order.getStatus() == OrderStatus.CREATED);
	}

	@Override
	@Transactional
	public void markPaid(long orderId) {
		Order order = orderRepository.findById(orderId).orElseThrow();
		order.pay();
		inventoryApi.confirm(orderId, order.getProductId());
	}

	@Override
	@Transactional
	public void markFailed(long orderId) {
		Order order = orderRepository.findById(orderId).orElseThrow();
		order.fail();
		inventoryApi.release(orderId, order.getProductId());
	}

}
