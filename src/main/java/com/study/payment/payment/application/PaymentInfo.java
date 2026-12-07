package com.study.payment.payment.application;

import com.study.payment.payment.domain.Payment;
import java.time.Instant;

public record PaymentInfo(String paymentKey, long amount, long canceledAmount, String status, String method,
		Instant approvedAt) {

	static PaymentInfo from(Payment payment) {
		return new PaymentInfo(payment.getPaymentKey(), payment.getAmount(), payment.getCanceledAmount(),
				payment.getStatus().name(), payment.getMethod(), payment.getApprovedAt());
	}

}
