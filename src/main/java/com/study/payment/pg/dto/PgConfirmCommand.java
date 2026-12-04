package com.study.payment.pg.dto;

public record PgConfirmCommand(String paymentKey, String orderId, long amount) {

	public PgConfirmCommand {
		if (paymentKey == null || paymentKey.isBlank() || paymentKey.length() > 200) {
			throw new IllegalArgumentException("paymentKey must be 1-200 characters");
		}
		if (orderId == null || !orderId.matches("[A-Za-z0-9_=-]{6,64}")) {
			throw new IllegalArgumentException("invalid orderId: " + orderId);
		}
		if (amount <= 0) {
			throw new IllegalArgumentException("amount must be positive: " + amount);
		}
	}

}
