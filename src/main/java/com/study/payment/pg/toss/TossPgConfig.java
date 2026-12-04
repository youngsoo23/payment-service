package com.study.payment.pg.toss;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("toss")
@EnableConfigurationProperties(TossProperties.class)
public class TossPgConfig {

	@Bean
	TossPgClient tossPgClient(TossProperties properties) {
		return new TossPgClient(properties);
	}

}
