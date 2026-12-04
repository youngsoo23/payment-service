package com.study.payment.pg.dto;

public enum PgPaymentStatus {
	READY, IN_PROGRESS, WAITING_FOR_DEPOSIT, DONE, CANCELED, PARTIAL_CANCELED, ABORTED, EXPIRED
}
