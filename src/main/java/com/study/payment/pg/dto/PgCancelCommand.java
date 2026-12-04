package com.study.payment.pg.dto;

/** cancelAmount가 null이면 전체 취소. */
public record PgCancelCommand(String paymentKey, String cancelReason, Long cancelAmount) {

	public PgCancelCommand {
		if (paymentKey == null || paymentKey.isBlank() || paymentKey.length() > 200) {
			throw new IllegalArgumentException("paymentKey must be 1-200 characters");
		}
		if (cancelReason == null || cancelReason.isBlank() || cancelReason.length() > 200) {
			throw new IllegalArgumentException("cancelReason must be 1-200 characters");
		}
		if (cancelAmount != null && cancelAmount <= 0) {
			throw new IllegalArgumentException("cancelAmount must be positive: " + cancelAmount);
		}
	}

}
