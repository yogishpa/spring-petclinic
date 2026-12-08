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

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/**
 * HTTP tests for the X-Actor filter (item 1) and GET /audit (item 2).
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class AuditEndpointTests {

	@LocalServerPort
	int port;

	@Autowired
	private AuditLogRepository audits;

	private RestClient client() {
		return RestClient.builder().baseUrl("http://localhost:" + port).defaultStatusHandler(s -> true, (req, res) -> {
		}).build();
	}

	private ResponseEntity<String> get(String uri) {
		return client().get().uri(uri).retrieve().toEntity(String.class);
	}

	@Test
	@Disabled("needs item 2")
	void returnsPageShape() {
		ResponseEntity<String> r = get("/audit");
		assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(r.getBody()).contains("\"content\"", "\"page\"", "\"size\"", "\"totalElements\"", "\"totalPages\"");
	}

	@Test
	@Disabled("needs item 2")
	void defaultSizeIs20() {
		assertThat(get("/audit").getBody()).contains("\"size\":20");
	}

	@Test
	@Disabled("needs item 2")
	void honoursPageAndSize() {
		assertThat(get("/audit?page=1&size=5").getBody()).contains("\"page\":1", "\"size\":5");
	}

	@Test
	@Disabled("needs item 2")
	void sizeAbove100IsCappedOrRejected() {
		ResponseEntity<String> r = get("/audit?size=101");
		assertThat(r.getStatusCode().value()).isIn(200, 400);
		if (r.getStatusCode() == HttpStatus.OK) {
			assertThat(r.getBody()).contains("\"size\":100");
		}
	}

	@Test
	@Disabled("needs item 2")
	void size100IsAccepted() {
		assertThat(get("/audit?size=100").getStatusCode()).isEqualTo(HttpStatus.OK);
	}

	@Test
	@Disabled("needs item 2")
	void filtersByEntity() {
		ResponseEntity<String> r = get("/audit?entity=OWNER");
		assertThat(r.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(r.getBody()).doesNotContain("\"entityType\":\"PET\"", "\"entityType\":\"VISIT\"");
	}

	@Test
	@Disabled("needs item 2")
	void badEntityIs400() {
		assertThat(get("/audit?entity=CAT").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	@Disabled("needs item 2")
	void badFromIs400() {
		assertThat(get("/audit?from=yesterday").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	@Disabled("needs item 2")
	void badToIs400() {
		assertThat(get("/audit?to=tomorrow").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	@Disabled("needs item 2")
	void fromAfterToIs400() {
		assertThat(get("/audit?from=2030-01-02T00:00:00Z&to=2030-01-01T00:00:00Z").getStatusCode())
			.isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	@Disabled("needs item 2")
	void validRangeIs200() {
		assertThat(get("/audit?from=2030-01-01T00:00:00Z&to=2030-01-02T00:00:00Z").getStatusCode())
			.isEqualTo(HttpStatus.OK);
	}

	@Test
	@Disabled("needs item 2")
	void negativePageIs400() {
		assertThat(get("/audit?page=-1").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	@Disabled("needs items 1 and 2")
	void actorHeaderIsRecordedForWebChange() {
		ResponseEntity<String> r = client().post()
			.uri("/owners/new")
			.header("X-Actor", "bob")
			.header("Content-Type", "application/x-www-form-urlencoded")
			.body("firstName=Hdr&lastName=Test&address=1+St&city=T&telephone=1234567890")
			.retrieve()
			.toEntity(String.class);
		assertThat(r.getStatusCode().is3xxRedirection()).isTrue();
		assertThat(get("/audit?entity=OWNER&size=100").getBody()).contains("\"actor\":\"bob\"");
	}

	@Test
	@Disabled("needs items 1 and 2")
	void missingActorHeaderIsAnonymous() {
		client().post()
			.uri("/owners/new")
			.header("Content-Type", "application/x-www-form-urlencoded")
			.body("firstName=Anon&lastName=Test&address=1+St&city=T&telephone=1234567890")
			.retrieve()
			.toBodilessEntity();
		assertThat(get("/audit?entity=OWNER&size=100").getBody()).contains("\"actor\":\"anonymous\"");
	}

	@Test
	@Disabled("needs item 1")
	void actorHeaderIsTruncatedTo100() {
		client().post()
			.uri("/owners/new")
			.header("X-Actor", "a".repeat(300))
			.header("Content-Type", "application/x-www-form-urlencoded")
			.body("firstName=Long&lastName=Test&address=1+St&city=T&telephone=1234567890")
			.retrieve()
			.toBodilessEntity();
		assertThat(audits.findAll()).allSatisfy(a -> assertThat(a.getActor().length()).isLessThanOrEqualTo(100));
	}

}
