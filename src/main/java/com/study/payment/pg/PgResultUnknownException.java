package com.study.payment.pg;

/** PG가 요청을 처리했는지 알 수 없는 경우. 실패로 확정하지 않고 PG 조회로 확인한다 (ADR-0004, ADR-0006). */
public class PgResultUnknownException extends RuntimeException {

	private final String code;

	public PgResultUnknownException(String code, String message) {
		this(code, message, null);
	}

	public PgResultUnknownException(String code, String message, Throwable cause) {
		super(code == null ? message : code + ": " + message, cause);
		this.code = code;
	}

	/** PG가 에러 코드를 주지 않았으면(타임아웃, 연결 오류 등) null. */
	public String code() {
		return code;
	}

}
