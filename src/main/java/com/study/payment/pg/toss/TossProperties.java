package com.study.payment.pg.toss;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("pg.toss")
public record TossProperties(String baseUrl, String secretKey, Duration connectTimeout, Duration readTimeout) {

	public TossProperties {
		// 실결제 금지: 테스트 키가 아니면 기동하지 않는다. 키 값은 메시지에 넣지 않는다.
		if (secretKey == null || !secretKey.startsWith("test_")) {
			throw new IllegalStateException("pg.toss.secret-key (TOSS_SECRET_KEY) must be a Toss test key (test_...)");
		}
	}

	@Override
	public String toString() {
		return "TossProperties[baseUrl=" + baseUrl + ", connectTimeout=" + connectTimeout + ", readTimeout="
				+ readTimeout + "]";
	}

}
