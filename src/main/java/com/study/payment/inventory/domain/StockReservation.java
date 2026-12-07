package com.study.payment.inventory.domain;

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
@Table(name = "stock_reservation")
public class StockReservation extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long orderId;

	private int quantity;

	@Enumerated(EnumType.STRING)
	private ReservationStatus status;

	private Instant expiresAt;

	protected StockReservation() {
	}

	public StockReservation(Long orderId, int quantity, Instant expiresAt) {
		this.orderId = orderId;
		this.quantity = quantity;
		this.status = ReservationStatus.RESERVED;
		this.expiresAt = expiresAt;
	}

	public void confirm() {
		transitionFromReserved(ReservationStatus.CONFIRMED);
	}

	public void release() {
		transitionFromReserved(ReservationStatus.RELEASED);
	}

	private void transitionFromReserved(ReservationStatus next) {
		if (status != ReservationStatus.RESERVED) {
			throw new IllegalStateException("reservation cannot change from " + status + " to " + next);
		}
		status = next;
	}

	public int getQuantity() {
		return quantity;
	}

	public ReservationStatus getStatus() {
		return status;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

}
