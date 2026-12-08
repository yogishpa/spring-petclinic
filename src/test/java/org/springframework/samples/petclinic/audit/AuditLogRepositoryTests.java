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

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Repository search tests on the embedded H2 database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
class AuditLogRepositoryTests {

	private static final Instant T0 = Instant.parse("2030-01-01T00:00:00Z");

	@Autowired
	private AuditLogRepository repo;

	private AuditLog a1, a2, a3, a4;

	@BeforeEach
	void setUp() {
		repo.deleteAll();
		a1 = repo.save(row(AuditEntityType.OWNER, AuditAction.CREATE, 0));
		a2 = repo.save(row(AuditEntityType.PET, AuditAction.CREATE, 10));
		a3 = repo.save(row(AuditEntityType.OWNER, AuditAction.UPDATE, 20));
		// same timestamp as a3: id desc must break the tie
		a4 = repo.save(row(AuditEntityType.VISIT, AuditAction.DELETE, 20));
	}

	private AuditLog row(AuditEntityType type, AuditAction action, int seconds) {
		return new AuditLog(type, 1, action, "tester", T0.plusSeconds(seconds), "{}", "{\"a\":\"b\"}");
	}

	private Page<AuditLog> search(AuditEntityType t, Instant from, Instant to, Pageable p) {
		return repo.search(t, from, to, p);
	}

	@Test
	void allNullParamsReturnEverythingOrdered() {
		Page<AuditLog> page = search(null, null, null, PageRequest.of(0, 10));
		assertThat(page.getContent()).containsExactly(a4, a3, a2, a1);
		assertThat(page.getTotalElements()).isEqualTo(4);
	}

	@Test
	void ordersByCreatedAtThenIdDescending() {
		List<AuditLog> rows = search(null, null, null, PageRequest.of(0, 10)).getContent();
		assertThat(rows.get(0).getId()).isGreaterThan(rows.get(1).getId());
		assertThat(rows.get(0).getCreatedAt()).isEqualTo(rows.get(1).getCreatedAt());
	}

	@Test
	void filtersByType() {
		assertThat(search(AuditEntityType.OWNER, null, null, PageRequest.of(0, 10)).getContent()).containsExactly(a3,
				a1);
		assertThat(search(AuditEntityType.PET, null, null, PageRequest.of(0, 10)).getContent()).containsExactly(a2);
	}

	@Test
	void filtersByFromInclusive() {
		assertThat(search(null, T0.plusSeconds(10), null, PageRequest.of(0, 10)).getContent()).containsExactly(a4, a3,
				a2);
	}

	@Test
	void filtersByToInclusive() {
		assertThat(search(null, null, T0.plusSeconds(10), PageRequest.of(0, 10)).getContent()).containsExactly(a2, a1);
	}

	@Test
	void combinesAllFilters() {
		Page<AuditLog> page = search(AuditEntityType.OWNER, T0.plusSeconds(5), T0.plusSeconds(25),
				PageRequest.of(0, 10));
		assertThat(page.getContent()).containsExactly(a3);
	}

	@Test
	void emptyWhenNothingMatches() {
		Page<AuditLog> page = search(AuditEntityType.PET, T0.plusSeconds(15), null, PageRequest.of(0, 10));
		assertThat(page.getContent()).isEmpty();
		assertThat(page.getTotalElements()).isZero();
	}

	@Test
	void pagesResults() {
		Page<AuditLog> p0 = search(null, null, null, PageRequest.of(0, 3));
		Page<AuditLog> p1 = search(null, null, null, PageRequest.of(1, 3));
		assertThat(p0.getContent()).containsExactly(a4, a3, a2);
		assertThat(p1.getContent()).containsExactly(a1);
		assertThat(p0.getTotalPages()).isEqualTo(2);
		assertThat(p0.getTotalElements()).isEqualTo(4);
	}

	@Test
	void pageBeyondEndIsEmptyButKeepsTotal() {
		Page<AuditLog> page = search(null, null, null, PageRequest.of(5, 3));
		assertThat(page.getContent()).isEmpty();
		assertThat(page.getTotalElements()).isEqualTo(4);
	}

	@Test
	void persistsAllFields() {
		AuditLog found = repo.findById(a1.getId()).orElseThrow();
		assertThat(found.getEntityType()).isEqualTo(AuditEntityType.OWNER);
		assertThat(found.getEntityId()).isEqualTo(1);
		assertThat(found.getAction()).isEqualTo(AuditAction.CREATE);
		assertThat(found.getActor()).isEqualTo("tester");
		assertThat(found.getCreatedAt()).isEqualTo(T0);
		assertThat(found.getBeforeJson()).isEqualTo("{}");
		assertThat(found.getAfterJson()).isEqualTo("{\"a\":\"b\"}");
	}

	@Test
	void storesLongJson() {
		String big = "x".repeat(5000);
		AuditLog saved = repo
			.saveAndFlush(new AuditLog(AuditEntityType.OWNER, 2, AuditAction.UPDATE, "t", T0, big, big));
		repo.flush();
		assertThat(repo.findById(saved.getId()).orElseThrow().getAfterJson()).hasSize(5000);
	}

}
