package com.study.payment.inventory.infra;

import com.study.payment.inventory.domain.StockReservation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

	Optional<StockReservation> findByOrderId(Long orderId);

}
