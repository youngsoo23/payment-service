package com.study.payment.pg.toss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.study.payment.pg.PgRejectedException;
import com.study.payment.pg.PgResultUnknownException;
import com.study.payment.pg.dto.PgCancelCommand;
import com.study.payment.pg.dto.PgConfirmCommand;
import com.study.payment.pg.dto.PgPayment;
import com.study.payment.pg.dto.PgPaymentStatus;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TossPgClientTest {

	private static final String PAYMENT_JSON = """
			{"paymentKey":"pk-1","orderId":"ORD-123456","status":"DONE","totalAmount":10000,
			 "balanceAmount":10000,"method":"카드","approvedAt":"2026-01-01T10:00:00+09:00","unused":{"a":1}}""";

	private static final PgConfirmCommand CONFIRM = new PgConfirmCommand("pk-1", "ORD-123456", 10_000);

	private final List<Recorded> requests = new ArrayList<>();

	private HttpServer server;

	private ExecutorService executor;

	private volatile int status = 200;

	private volatile String body = PAYMENT_JSON;

	private volatile long delayMillis;

	@BeforeEach
	void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		executor = Executors.newCachedThreadPool();
		server.setExecutor(executor);
		server.createContext("/", exchange -> {
			requests.add(new Recorded(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
					exchange.getRequestHeaders().getFirst("Authorization"),
					new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
			try {
				Thread.sleep(delayMillis);
			}
			catch (InterruptedException e) {
				return;
			}
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, bytes.length);
			exchange.getResponseBody().write(bytes);
			exchange.close();
		});
		server.start();
	}

	@AfterEach
	void stopServer() {
		server.stop(0);
		executor.shutdownNow();
	}

	@Test
	void confirmSendsRequestAndMapsResponse() {
		PgPayment payment = client().confirm(CONFIRM);

		assertThat(payment.status()).isEqualTo(PgPaymentStatus.DONE);
		assertThat(payment.totalAmount()).isEqualTo(10_000);
		assertThat(payment.method()).isEqualTo("카드");
		assertThat(payment.approvedAt()).isEqualTo(OffsetDateTime.parse("2026-01-01T10:00:00+09:00"));
		assertThat(payment.rawResponse()).isEqualTo(PAYMENT_JSON);
		Recorded request = requests.getFirst();
		assertThat(request.method()).isEqualTo("POST");
		assertThat(request.path()).isEqualTo("/v1/payments/confirm");
		assertThat(request.authorization()).isEqualTo(
				"Basic " + Base64.getEncoder().encodeToString("test_sk_dummy:".getBytes(StandardCharsets.UTF_8)));
		assertThat(request.body()).contains("\"paymentKey\":\"pk-1\"", "\"orderId\":\"ORD-123456\"",
				"\"amount\":10000");
	}

	@Test
	void getAndCancelUsePaymentKeyPaths() {
		client().get("pk-1");
		client().cancel(new PgCancelCommand("pk-1", "change of mind", null));
		client().cancel(new PgCancelCommand("pk-1", "change of mind", 3_000L));

		assertThat(requests).extracting(Recorded::method, Recorded::path)
			.containsExactly(tuple("GET", "/v1/payments/pk-1"),
					tuple("POST", "/v1/payments/pk-1/cancel"),
					tuple("POST", "/v1/payments/pk-1/cancel"));
		assertThat(requests.get(1).body()).contains("cancelReason").doesNotContain("cancelAmount");
		assertThat(requests.get(2).body()).contains("\"cancelAmount\":3000");
	}

	@ParameterizedTest
	@CsvSource({ "403, REJECT_CARD_PAYMENT", "400, INVALID_REJECT_CARD", "404, NOT_FOUND_PAYMENT",
			"403, NOT_CANCELABLE_AMOUNT", "401, UNAUTHORIZED_KEY" })
	void listedClientErrorsAreRejections(int httpStatus, String code) {
		respond(httpStatus, "{\"code\":\"" + code + "\",\"message\":\"no\"}");

		assertThatThrownBy(() -> client().confirm(CONFIRM)).isInstanceOfSatisfying(PgRejectedException.class,
				e -> assertThat(e.code()).isEqualTo(code));
	}

	@ParameterizedTest
	@CsvSource({ "400, PROVIDER_ERROR", "400, ALREADY_PROCESSED_PAYMENT", "400, ALREADY_CANCELED_PAYMENT",
			"400, SOMETHING_NEW", "500, FAILED_INTERNAL_SYSTEM_PROCESSING", "500, REJECT_CARD_PAYMENT" })
	void otherErrorsLeaveResultUnknown(int httpStatus, String code) {
		respond(httpStatus, "{\"code\":\"" + code + "\",\"message\":\"?\"}");

		assertThatThrownBy(() -> client().confirm(CONFIRM)).isInstanceOfSatisfying(PgResultUnknownException.class,
				e -> assertThat(e.code()).isEqualTo(code));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "<html>", "{}",
			"{\"paymentKey\":\"pk-1\",\"orderId\":\"ORD-123456\",\"status\":\"NEW_STATUS\",\"totalAmount\":1,\"balanceAmount\":1}",
			"{\"paymentKey\":\"pk-1\",\"orderId\":\"ORD-123456\",\"status\":\"DONE\",\"balanceAmount\":1}" })
	void unreadableSuccessResponseLeavesResultUnknown(String responseBody) {
		respond(200, responseBody);

		assertThatThrownBy(() -> client().confirm(CONFIRM)).isInstanceOf(PgResultUnknownException.class);
	}

	@Test
	void nonJsonErrorLeavesResultUnknown() {
		respond(403, "<html>blocked</html>");

		assertThatThrownBy(() -> client().confirm(CONFIRM)).isInstanceOf(PgResultUnknownException.class);
	}

	@Test
	void readTimeoutLeavesResultUnknownWithoutRetry() {
		delayMillis = 2_000;

		assertThatThrownBy(() -> client().confirm(CONFIRM)).isInstanceOf(PgResultUnknownException.class);
		assertThat(requests).hasSize(1);
	}

	@Test
	void connectionFailureLeavesResultUnknown() {
		TossPgClient client = client();
		server.stop(0);

		assertThatThrownBy(() -> client.confirm(CONFIRM)).isInstanceOf(PgResultUnknownException.class);
	}

	private void respond(int httpStatus, String responseBody) {
		status = httpStatus;
		body = responseBody;
	}

	private TossPgClient client() {
		return new TossPgClient(new TossProperties("http://127.0.0.1:" + server.getAddress().getPort(),
				"test_sk_dummy", Duration.ofSeconds(1), Duration.ofMillis(500)));
	}

	private record Recorded(String method, String path, String authorization, String body) {
	}

}
