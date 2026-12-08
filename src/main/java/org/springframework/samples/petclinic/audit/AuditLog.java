/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.audit;

import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One row per audited change to an Owner, Pet or Visit.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Enumerated(EnumType.STRING)
	@Column(name = "entity_type", nullable = false, length = 20)
	private AuditEntityType entityType;

	@Column(name = "entity_id")
	private Integer entityId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditAction action;

	@Column(length = 100)
	private String actor;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	@Column(name = "before_json")
	private String beforeJson;

	@JdbcTypeCode(SqlTypes.LONGVARCHAR)
	@Column(name = "after_json")
	private String afterJson;

	protected AuditLog() {
	}

	public AuditLog(AuditEntityType entityType, Integer entityId, AuditAction action, String actor, Instant createdAt,
			String beforeJson, String afterJson) {
		this.entityType = entityType;
		this.entityId = entityId;
		this.action = action;
		this.actor = actor;
		this.createdAt = createdAt;
		this.beforeJson = beforeJson;
		this.afterJson = afterJson;
	}

	public Integer getId() {
		return id;
	}

	public AuditEntityType getEntityType() {
		return entityType;
	}

	public Integer getEntityId() {
		return entityId;
	}

	public AuditAction getAction() {
		return action;
	}

	public String getActor() {
		return actor;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public String getBeforeJson() {
		return beforeJson;
	}

	public String getAfterJson() {
		return afterJson;
	}

}
