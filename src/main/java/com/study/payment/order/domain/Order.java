package com.study.payment.order.domain;

import com.study.payment.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String orderNo;

	private Long productId;

	private int quantity;

	private long amount;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	protected Order() {
	}

	private Order(String orderNo, Long productId, int quantity, long amount) {
		this.orderNo = orderNo;
		this.productId = productId;
		this.quantity = quantity;
		this.amount = amount;
		this.status = OrderStatus.CREATED;
	}

	public static Order create(long productId, long unitPrice, int quantity) {
		if (quantity <= 0) {
			throw new IllegalArgumentException("quantity must be positive: " + quantity);
		}
		String orderNo = "ORD-" + UUID.randomUUID().toString().replace("-", "");
		return new Order(orderNo, productId, quantity, Math.multiplyExact(unitPrice, quantity));
	}

	public Long getId() {
		return id;
	}

	public String getOrderNo() {
		return orderNo;
	}

	public int getQuantity() {
		return quantity;
	}

	public long getAmount() {
		return amount;
	}

	public OrderStatus getStatus() {
		return status;
	}

}
