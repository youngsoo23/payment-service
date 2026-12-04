package com.study.payment.pg.toss;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.study.payment.pg.PgClient;
import com.study.payment.pg.PgRejectedException;
import com.study.payment.pg.PgResultUnknownException;
import com.study.payment.pg.dto.PgCancelCommand;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;
import com.study.payment.pg.dto.PgPaymentStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class TossPgClient implements PgClient {

	/** 처리되지 않았음이 확실한 에러 코드만 둔다. 목록에 없으면 결과 불명이다 (ADR-0006). */
	private static final Set<String> REJECTION_CODES = Set.of("REJECT_CARD_PAYMENT", "REJECT_CARD_COMPANY",
			"REJECT_ACCOUNT_PAYMENT", "INVALID_REJECT_CARD", "NOT_FOUND_PAYMENT_SESSION", "NOT_FOUND_PAYMENT",
			"NOT_CANCELABLE_PAYMENT", "NOT_CANCELABLE_AMOUNT", "EXCEED_CANCEL_LIMIT", "UNAUTHORIZED_KEY");

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	private final RestClient restClient;

	TossPgClient(TossProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.readTimeout());
		this.restClient = RestClient.builder()
			.baseUrl(properties.baseUrl())
			.requestFactory(requestFactory)
			.defaultHeaders(headers -> headers.setBasicAuth(properties.secretKey(), "", StandardCharsets.UTF_8))
			.build();
	}

	@Override
	public PgPayment confirm(PgConfirmCommand command) {
		return execute(restClient.post()
			.uri("/v1/payments/confirm")
			.contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("paymentKey", command.paymentKey(), "orderId", command.orderId(), "amount",
					command.amount())));
	}

	@Override
	public PgPayment get(String paymentKey) {
		return execute(restClient.get().uri("/v1/payments/{paymentKey}", paymentKey));
	}

	@Override
	public PgPayment cancel(PgCancelCommand command) {
		Map<String, Object> body = new HashMap<>();
		body.put("cancelReason", command.cancelReason());
		if (command.cancelAmount() != null) {
			body.put("cancelAmount", command.cancelAmount());
		}
		return execute(restClient.post()
			.uri("/v1/payments/{paymentKey}/cancel", command.paymentKey())
			.contentType(MediaType.APPLICATION_JSON)
			.body(body));
	}

	private PgPayment execute(RestClient.RequestHeadersSpec<?> request) {
		Response response;
		try {
			response = request.exchange((req, res) -> new Response(res.getStatusCode(),
					new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8)));
		}
		catch (RestClientException e) {
			throw new PgResultUnknownException(null, "PG request failed", e);
		}
		if (response.status().is2xxSuccessful()) {
			return toPayment(response.body());
		}
		throw toException(response);
	}

	private PgPayment toPayment(String body) {
		JsonNode json = parse(body);
		try {
			String approvedAt = optionalText(json, "approvedAt");
			return new PgPayment(requiredText(json, "paymentKey"), requiredText(json, "orderId"),
					PgPaymentStatus.valueOf(requiredText(json, "status")), requiredAmount(json, "totalAmount"),
					requiredAmount(json, "balanceAmount"), optionalText(json, "method"),
					approvedAt == null ? null : OffsetDateTime.parse(approvedAt), body);
		}
		catch (IllegalArgumentException | DateTimeParseException e) {
			throw new PgResultUnknownException(null, "unreadable PG payment response", e);
		}
	}

	private RuntimeException toException(Response response) {
		JsonNode json = parse(response.body());
		String code = optionalText(json, "code");
		String message = optionalText(json, "message");
		if (response.status().is4xxClientError() && code != null && REJECTION_CODES.contains(code)) {
			return new PgRejectedException(code, message, response.body());
		}
		return new PgResultUnknownException(code, "PG responded " + response.status().value() + " " + message);
	}

	private JsonNode parse(String body) {
		try {
			return jsonMapper.readTree(body);
		}
		catch (JacksonException e) {
			throw new PgResultUnknownException(null, "PG response is not JSON", e);
		}
	}

	private static String optionalText(JsonNode json, String field) {
		JsonNode value = json.path(field);
		return value.isString() ? value.stringValue() : null;
	}

	private static String requiredText(JsonNode json, String field) {
		String value = optionalText(json, field);
		if (value == null) {
			throw new IllegalArgumentException("missing field: " + field);
		}
		return value;
	}

	private static long requiredAmount(JsonNode json, String field) {
		JsonNode value = json.path(field);
		if (!value.isIntegralNumber() || !value.canConvertToLong()) {
			throw new IllegalArgumentException("missing or non-integer amount: " + field);
		}
		return value.longValue();
	}

	private record Response(HttpStatusCode status, String body) {
	}

}
