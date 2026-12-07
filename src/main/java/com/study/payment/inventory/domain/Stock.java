package com.study.payment.inventory.domain;

import com.study.payment.common.error.BusinessException;
import com.study.payment.common.error.ErrorCode;
import com.study.payment.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * S1은 의도적으로 락과 버전 없이 읽고 수정한다 (ADR-0003). 동시 요청에서는 갱신이 유실된다.
 */
@Entity
@Table(name = "stock")
public class Stock extends BaseEntity {

	@Id
	private Long productId;

	private int total;

	private int available;

	private int reserved;

	protected Stock() {
	}

	public Stock(Long productId, int total) {
		this.productId = productId;
		this.total = total;
		this.available = total;
	}

	public void reserve(int quantity) {
		if (quantity <= 0) {
			throw new IllegalArgumentException("quantity must be positive: " + quantity);
		}
		if (quantity > available) {
			throw new BusinessException(ErrorCode.OUT_OF_STOCK);
		}
		available -= quantity;
		reserved += quantity;
	}

	/** 선점한 수량을 판매로 확정한다. total은 변하지 않는다. */
	public void confirm(int quantity) {
		deductReserved(quantity);
	}

	/** 선점한 수량을 판매 가능 재고로 되돌린다. */
	public void release(int quantity) {
		deductReserved(quantity);
		available += quantity;
	}

	private void deductReserved(int quantity) {
		if (quantity <= 0 || quantity > reserved) {
			throw new IllegalStateException("invalid quantity " + quantity + " for reserved " + reserved);
		}
		reserved -= quantity;
	}

	public int getTotal() {
		return total;
	}

	public int getAvailable() {
		return available;
	}

	public int getReserved() {
		return reserved;
	}

}
