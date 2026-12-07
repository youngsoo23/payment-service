package com.study.payment.inventory.application;

/** 다른 모듈이 inventory를 사용하는 유일한 통로. */
public interface InventoryApi {

	ProductInfo getProduct(long productId);

	ProductStockInfo getProductStock(long productId);

	/** 호출자의 트랜잭션에 참여한다. 재고가 부족하면 OUT_OF_STOCK. */
	void reserve(long orderId, long productId, int quantity);

	/** 주문의 선점을 판매로 확정한다. 호출자의 트랜잭션에 참여한다. */
	void confirm(long orderId, long productId);

	/** 주문의 선점을 해제해 재고를 복구한다. 호출자의 트랜잭션에 참여한다. */
	void release(long orderId, long productId);

}
