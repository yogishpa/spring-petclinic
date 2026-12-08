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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Instant;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.DockerClientFactory;

/**
 * PostgreSQL rejects untyped null parameters; the search query casts them. Same setup as
 * PostgresIntegrationTests (docker compose); skipped without Docker.
 */
@SpringBootTest(properties = { "spring.docker.compose.skip.in-tests=false",
		"spring.docker.compose.start.arguments=--force-recreate,--renew-anon-volumes,postgres" })
@ActiveProfiles("postgres")
@DisabledInNativeImage
class AuditLogPostgresTests {

	@Autowired
	private AuditLogRepository repo;

	@BeforeAll
	static void available() {
		assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker not available");
	}

	@Test
	void searchWithNullParamsWorks() {
		repo.save(new AuditLog(AuditEntityType.OWNER, 1, AuditAction.CREATE, "t", Instant.now(), null, "{}"));
		assertThat(repo.search(null, null, null, PageRequest.of(0, 10)).getTotalElements()).isPositive();
	}

	@Test
	void searchWithAllParamsWorks() {
		Instant now = Instant.now();
		assertThat(repo.search(AuditEntityType.PET, now.minusSeconds(60), now.plusSeconds(60), PageRequest.of(0, 10)))
			.isNotNull();
	}

}
