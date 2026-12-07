package com.study.payment.payment.domain;

import com.study.payment.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "payment")
public class Payment extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long orderId;

	private String paymentKey;

	private long amount;

	private long canceledAmount;

	@Enumerated(EnumType.STRING)
	private PaymentStatus status;

	private String method;

	private Instant approvedAt;

	protected Payment() {
	}

	public Payment(Long orderId, String paymentKey, long amount) {
		this.orderId = orderId;
		this.paymentKey = paymentKey;
		this.amount = amount;
		this.status = PaymentStatus.READY;
	}

	public void start() {
		transition(PaymentStatus.READY, PaymentStatus.IN_PROGRESS);
	}

	public void approve(String method, Instant approvedAt) {
		transition(PaymentStatus.IN_PROGRESS, PaymentStatus.DONE);
		this.method = method;
		this.approvedAt = approvedAt;
	}

	public void fail() {
		transition(PaymentStatus.IN_PROGRESS, PaymentStatus.FAILED);
	}

	private void transition(PaymentStatus from, PaymentStatus to) {
		if (status != from) {
			throw new IllegalStateException("payment cannot change from " + status + " to " + to);
		}
		status = to;
	}

	public Long getId() {
		return id;
	}

	public Long getOrderId() {
		return orderId;
	}

	public String getPaymentKey() {
		return paymentKey;
	}

	public long getAmount() {
		return amount;
	}

	public long getCanceledAmount() {
		return canceledAmount;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getMethod() {
		return method;
	}

	public Instant getApprovedAt() {
		return approvedAt;
	}

}
