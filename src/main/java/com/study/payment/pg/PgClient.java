package com.study.payment.pg;

import com.study.payment.pg.dto.PgCancelCommand;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;

/**
 * PG 호출 창구. 모든 메서드는 {@link PgRejectedException}(처리되지 않았음이 확실) 또는
 * {@link PgResultUnknownException}(처리 여부를 모름)을 던질 수 있다. 자동 재시도는 하지 않는다.
 * 네트워크 호출이므로 DB 트랜잭션 밖에서 호출한다.
 */
public interface PgClient {

	PgPayment confirm(PgConfirmCommand command);

	PgPayment get(String paymentKey);

	PgPayment cancel(PgCancelCommand command);

}
