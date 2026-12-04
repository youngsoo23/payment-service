package com.study.payment.pg;

/** PG가 요청을 거절해 처리되지 않았음이 확실한 경우 (ADR-0006). */
public class PgRejectedException extends RuntimeException {

	private final String code;

	private final String rawResponse;

	public PgRejectedException(String code, String message, String rawResponse) {
		super(code + ": " + message);
		this.code = code;
		this.rawResponse = rawResponse;
	}

	public String code() {
		return code;
	}

	public String rawResponse() {
		return rawResponse;
	}

}
