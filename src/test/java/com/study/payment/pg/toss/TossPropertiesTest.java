package com.study.payment.pg.toss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TossPropertiesTest {

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "live_sk_dummy", "sk_dummy" })
	void rejectsNonTestKeys(String key) {
		assertThatThrownBy(() -> properties(key)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void toStringHidesSecretKey() {
		assertThat(properties("test_sk_dummy").toString()).doesNotContain("test_sk_dummy");
	}

	private TossProperties properties(String key) {
		return new TossProperties("https://example.invalid", key, Duration.ofSeconds(1), Duration.ofSeconds(1));
	}

}
