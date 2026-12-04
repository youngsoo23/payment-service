package com.study.payment.pg;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;

import com.study.payment.pg.mock.MockPgClient;
import com.study.payment.pg.toss.TossPgConfig;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PgClientProfileTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
		.withBean(Clock.class, Clock::systemUTC)
		.withUserConfiguration(MockPgClient.class, TossPgConfig.class)
		.withPropertyValues("pg.toss.base-url=https://example.invalid", "pg.toss.connect-timeout=3s",
				"pg.toss.read-timeout=10s");

	@Test
	void usesMockByDefault() {
		runner.run(context -> assertThat(context).getBean(PgClient.class).isInstanceOf(MockPgClient.class));
	}

	@Test
	void usesTossWithTossProfile() {
		runner.withPropertyValues("spring.profiles.active=toss", "pg.toss.secret-key=test_sk_dummy")
			.run(context -> assertThat(context).hasSingleBean(PgClient.class).doesNotHaveBean(MockPgClient.class));
	}

	@Test
	void failsToStartWithTossProfileAndNoKey() {
		runner.withPropertyValues("spring.profiles.active=toss", "pg.toss.secret-key=")
			.run(context -> assertThat(context).hasFailed());
	}

}
