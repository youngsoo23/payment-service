package com.study.payment.order.application;

/** payable은 아직 결제할 수 있는 주문(CREATED)인지 나타낸다. */
public record OrderInfo(long id, String orderNo, long amount, boolean payable) {
}
