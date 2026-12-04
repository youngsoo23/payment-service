package com.study.payment.pg.dto;

import java.time.OffsetDateTime;

/**
 * @param totalAmount 최초 결제 금액 (취소해도 변하지 않는다)
 * @param balanceAmount 취소 가능한 잔액
 * @param method 결제 수단 (없으면 null)
 * @param approvedAt 승인 시각 (승인 전이면 null)
 * @param rawResponse PG 응답 원문 JSON
 */
public record PgPayment(String paymentKey, String orderId, PgPaymentStatus status, long totalAmount,
		long balanceAmount, String method, OffsetDateTime approvedAt, String rawResponse) {
}
