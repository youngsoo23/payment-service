package com.study.payment.payment.domain;

import com.study.payment.common.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "payment_history")
public class PaymentHistory extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long paymentId;

	@Enumerated(EnumType.STRING)
	private PaymentHistoryType type;

	private long amount;

	@Enumerated(EnumType.STRING)
	private PaymentStatus fromStatus;

	@Enumerated(EnumType.STRING)
	private PaymentStatus toStatus;

	@JdbcTypeCode(SqlTypes.JSON)
	private String pgResponse;

	protected PaymentHistory() {
	}

	public PaymentHistory(Long paymentId, PaymentHistoryType type, long amount, PaymentStatus fromStatus,
			PaymentStatus toStatus, String pgResponse) {
		this.paymentId = paymentId;
		this.type = type;
		this.amount = amount;
		this.fromStatus = fromStatus;
		this.toStatus = toStatus;
		this.pgResponse = pgResponse;
	}

}
