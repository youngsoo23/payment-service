package com.study.payment.order.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

record CreateOrderRequest(@NotNull Long productId, @NotNull @Positive Integer quantity) {
}
