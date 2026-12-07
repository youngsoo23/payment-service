package com.study.payment.order.application;

/** 다른 모듈이 order를 사용하는 유일한 통로. */
public interface OrderApi {

	/** 없으면 ORDER_NOT_FOUND. */
	OrderInfo getOrder(String orderNo);

	/** 주문을 PAID로 바꾸고 재고 선점을 확정한다. 호출자의 트랜잭션에 참여한다. */
	void markPaid(long orderId);

	/** 주문을 FAILED로 바꾸고 재고를 복구한다. 호출자의 트랜잭션에 참여한다. */
	void markFailed(long orderId);

}
