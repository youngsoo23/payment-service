package com.study.payment.payment.application;

import com.study.payment.common.error.BusinessException;
import com.study.payment.common.error.ErrorCode;
import com.study.payment.order.application.OrderApi;
import com.study.payment.order.application.OrderInfo;
import com.study.payment.payment.domain.Payment;
import com.study.payment.payment.domain.PaymentHistory;
import com.study.payment.payment.domain.PaymentHistoryType;
import com.study.payment.payment.domain.PaymentStatus;
import com.study.payment.payment.infra.PaymentHistoryRepository;
import com.study.payment.payment.infra.PaymentRepository;
import com.study.payment.pg.PgClient;
import com.study.payment.pg.PgRejectedException;
import com.study.payment.pg.PgResultUnknownException;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;
import com.study.payment.pg.dto.PgPaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PaymentService {

	private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

	private final PaymentRepository paymentRepository;
	private final PaymentHistoryRepository historyRepository;
	private final OrderApi orderApi;
	private final PgClient pgClient;
	private final TransactionTemplate transaction;

	PaymentService(PaymentRepository paymentRepository, PaymentHistoryRepository historyRepository, OrderApi orderApi,
			PgClient pgClient, TransactionTemplate transaction) {
		this.paymentRepository = paymentRepository;
		this.historyRepository = historyRepository;
		this.orderApi = orderApi;
		this.pgClient = pgClient;
		this.transaction = transaction;
	}

	/**
	 * PG 호출 중에 DB 트랜잭션을 열어두지 않도록 TX1(요청 기록) → PG → TX2(결과 반영)로 나눈다.
	 * 결과를 알 수 없으면 IN_PROGRESS인 결제를 그대로 돌려준다 (ADR-0004).
	 */
	public PaymentInfo confirm(String paymentKey, String orderNo, long amount) {
		Payment requested = start(paymentKey, orderNo, amount);
		PgPayment approved;
		try {
			approved = pgClient.confirm(new PgConfirmCommand(paymentKey, orderNo, amount));
		}
		catch (PgRejectedException e) {
			log.info("PG rejected paymentKey={} code={}", paymentKey, e.code());
			reject(requested.getId(), e.rawResponse());
			throw new BusinessException(ErrorCode.PAYMENT_REJECTED);
		}
		catch (PgResultUnknownException e) {
			log.warn("PG result unknown, payment stays IN_PROGRESS: paymentKey={}", paymentKey, e);
			return PaymentInfo.from(requested);
		}
		if (approved.status() != PgPaymentStatus.DONE || approved.totalAmount() != amount
				|| !approved.orderId().equals(orderNo)) {
			log.warn("unexpected PG response, payment stays IN_PROGRESS: paymentKey={} status={}", paymentKey,
					approved.status());
			return PaymentInfo.from(requested);
		}
		return approve(requested.getId(), approved);
	}

	public PaymentInfo get(String paymentKey) {
		return paymentRepository.findByPaymentKey(paymentKey)
			.map(PaymentInfo::from)
			.orElseThrow(() -> new BusinessException(ErrorCode.PAYMENT_NOT_FOUND));
	}

	private Payment start(String paymentKey, String orderNo, long amount) {
		try {
			return transaction.execute(status -> {
				OrderInfo order = orderApi.getOrder(orderNo);
				if (!order.payable()) {
					throw new BusinessException(ErrorCode.INVALID_ORDER_STATE);
				}
				if (order.amount() != amount) {
					throw new BusinessException(ErrorCode.AMOUNT_MISMATCH);
				}
				Payment payment = new Payment(order.id(), paymentKey, amount);
				payment.start();
				return paymentRepository.saveAndFlush(payment);
			});
		}
		catch (DataIntegrityViolationException e) {
			// order_id 또는 payment_key UNIQUE 위반 (ADR-0007)
			throw new BusinessException(ErrorCode.PAYMENT_ALREADY_REQUESTED);
		}
	}

	private PaymentInfo approve(long paymentId, PgPayment approved) {
		return transaction.execute(status -> {
			Payment payment = paymentRepository.findById(paymentId).orElseThrow();
			payment.approve(approved.method(),
					approved.approvedAt() == null ? null : approved.approvedAt().toInstant());
			orderApi.markPaid(payment.getOrderId());
			record(payment, approved.rawResponse());
			return PaymentInfo.from(payment);
		});
	}

	private void reject(long paymentId, String pgResponse) {
		transaction.executeWithoutResult(status -> {
			Payment payment = paymentRepository.findById(paymentId).orElseThrow();
			payment.fail();
			orderApi.markFailed(payment.getOrderId());
			record(payment, pgResponse);
		});
	}

	private void record(Payment payment, String pgResponse) {
		historyRepository.save(new PaymentHistory(payment.getId(), PaymentHistoryType.CONFIRM, payment.getAmount(),
				PaymentStatus.IN_PROGRESS, payment.getStatus(), pgResponse));
	}

}
