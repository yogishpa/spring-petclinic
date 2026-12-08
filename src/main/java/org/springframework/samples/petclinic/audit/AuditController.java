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
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Read-only, paginated view of the audit log.
 */
@RestController
class AuditController {

	private static final int MAX_SIZE = 100;

	private final AuditLogRepository repository;

	AuditController(AuditLogRepository repository) {
		this.repository = repository;
	}

	record AuditRow(Integer id, AuditEntityType entityType, Integer entityId, AuditAction action, String actor,
			Instant createdAt, String beforeJson, String afterJson) {
		static AuditRow from(AuditLog a) {
			return new AuditRow(a.getId(), a.getEntityType(), a.getEntityId(), a.getAction(), a.getActor(),
					a.getCreatedAt(), a.getBeforeJson(), a.getAfterJson());
		}
	}

	record AuditPage(List<AuditRow> content, int page, int size, long totalElements, int totalPages) {
	}

	@GetMapping("/audit")
	@ResponseBody
	AuditPage audit(@RequestParam(required = false) String entity, @RequestParam(required = false) String from,
			@RequestParam(required = false) String to, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (page < 0 || size < 1 || size > MAX_SIZE) {
			throw bad("page must be >= 0 and size must be 1.." + MAX_SIZE);
		}
		AuditEntityType type = null;
		if (entity != null && !entity.isBlank()) {
			try {
				type = AuditEntityType.valueOf(entity.trim().toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ex) {
				throw bad("entity must be OWNER, PET or VISIT");
			}
		}
		Instant fromTs = parse("from", from);
		Instant toTs = parse("to", to);
		if (fromTs != null && toTs != null && fromTs.isAfter(toTs)) {
			throw bad("from must not be after to");
		}
		Page<AuditLog> result = repository.search(type, fromTs, toTs, PageRequest.of(page, size));
		return new AuditPage(result.getContent().stream().map(AuditRow::from).toList(), result.getNumber(),
				result.getSize(), result.getTotalElements(), result.getTotalPages());
	}

	private static Instant parse(String name, String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Instant.parse(value.trim());
		}
		catch (DateTimeParseException ex) {
			throw bad(name + " must be an ISO-8601 instant");
		}
	}

	private static ResponseStatusException bad(String msg) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
	}

}
