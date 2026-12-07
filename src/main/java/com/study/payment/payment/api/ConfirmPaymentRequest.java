package com.study.payment.payment.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

record ConfirmPaymentRequest(@NotBlank @Size(max = 200) String paymentKey,
		@NotNull @Pattern(regexp = "[A-Za-z0-9_=-]{6,64}") String orderNo, @NotNull @Positive Long amount) {
}
