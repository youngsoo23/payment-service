package com.study.payment.common.persistence;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/** 모든 테이블의 기본 감사 컬럼. JPA를 거치지 않는 UPDATE는 직접 갱신해야 한다. */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

	@CreatedDate
	@Column(updatable = false)
	private Instant createdAt;

	@CreatedBy
	@Column(updatable = false)
	private String creator;

	@LastModifiedDate
	private Instant updatedAt;

	@LastModifiedBy
	private String updator;

	public Instant getCreatedAt() {
		return createdAt;
	}

	public String getCreator() {
		return creator;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public String getUpdator() {
		return updator;
	}

}
