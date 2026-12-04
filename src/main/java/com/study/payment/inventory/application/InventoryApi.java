package com.study.payment.inventory.application;

/** 다른 모듈이 inventory를 사용하는 유일한 통로. */
public interface InventoryApi {

	ProductInfo getProduct(long productId);

	ProductStockInfo getProductStock(long productId);

	/** 호출자의 트랜잭션에 참여한다. 재고가 부족하면 OUT_OF_STOCK. */
	void reserve(long orderId, long productId, int quantity);

}
