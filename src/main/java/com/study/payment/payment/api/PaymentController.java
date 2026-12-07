package com.study.payment.payment.api;

import com.study.payment.payment.application.PaymentInfo;
import com.study.payment.payment.application.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
class PaymentController {

	private final PaymentService paymentService;

	PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	/** 승인 결과를 알 수 없으면 202와 IN_PROGRESS. 클라이언트는 재결제하지 말고 조회해야 한다. */
	@PostMapping("/confirm")
	ResponseEntity<PaymentInfo> confirm(@Valid @RequestBody ConfirmPaymentRequest request) {
		PaymentInfo payment = paymentService.confirm(request.paymentKey(), request.orderNo(), request.amount());
		HttpStatus status = "IN_PROGRESS".equals(payment.status()) ? HttpStatus.ACCEPTED : HttpStatus.OK;
		return ResponseEntity.status(status).body(payment);
	}

	@GetMapping("/{paymentKey}")
	PaymentInfo get(@PathVariable String paymentKey) {
		return paymentService.get(paymentKey);
	}

}
