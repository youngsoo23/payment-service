package com.study.payment.common.error;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

	INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 값이 올바르지 않습니다."),
	PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다."),
	OUT_OF_STOCK(HttpStatus.CONFLICT, "재고가 부족합니다."),
	ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."),
	INVALID_ORDER_STATE(HttpStatus.CONFLICT, "결제할 수 없는 주문 상태입니다."),
	AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "결제 금액이 주문 금액과 다릅니다."),
	PAYMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."),
	PAYMENT_ALREADY_REQUESTED(HttpStatus.CONFLICT, "이미 결제가 요청되었습니다."),
	PAYMENT_REJECTED(HttpStatus.UNPROCESSABLE_CONTENT, "결제가 거절되었습니다.");

	private final HttpStatus status;
	private final String message;

	ErrorCode(HttpStatus status, String message) {
		this.status = status;
		this.message = message;
	}

	public HttpStatus status() {
		return status;
	}

	public String message() {
		return message;
	}

}
