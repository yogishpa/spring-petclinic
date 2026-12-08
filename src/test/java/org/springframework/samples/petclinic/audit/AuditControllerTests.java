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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuditController.class)
@DisabledInNativeImage
@DisabledInAotMode
class AuditControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuditLogRepository repository;

	@Test
	void returnsDtoWithDefaults() throws Exception {
		AuditLog row = new AuditLog(AuditEntityType.PET, 7, AuditAction.UPDATE, "bob",
				Instant.parse("2025-01-02T03:04:05Z"), "{\"a\":1}", "{\"a\":2}");
		given(repository.search(isNull(), isNull(), isNull(), eq(PageRequest.of(0, 20))))
			.willReturn(new PageImpl<>(List.of(row), PageRequest.of(0, 20), 1));

		mockMvc.perform(get("/audit"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.page").value(0))
			.andExpect(jsonPath("$.size").value(20))
			.andExpect(jsonPath("$.totalElements").value(1))
			.andExpect(jsonPath("$.totalPages").value(1))
			.andExpect(jsonPath("$.pageable").doesNotExist())
			.andExpect(jsonPath("$.content[0].entityType").value("PET"))
			.andExpect(jsonPath("$.content[0].entityId").value(7))
			.andExpect(jsonPath("$.content[0].action").value("UPDATE"))
			.andExpect(jsonPath("$.content[0].actor").value("bob"))
			.andExpect(jsonPath("$.content[0].createdAt").value("2025-01-02T03:04:05Z"))
			.andExpect(jsonPath("$.content[0].beforeJson").value("{\"a\":1}"))
			.andExpect(jsonPath("$.content[0].afterJson").value("{\"a\":2}"));
	}

	@Test
	void passesFiltersCaseInsensitive() throws Exception {
		Instant from = Instant.parse("2025-01-01T00:00:00Z");
		Instant to = Instant.parse("2025-02-01T00:00:00Z");
		given(repository.search(any(), any(), any(), any())).willReturn(new PageImpl<>(List.of()));

		mockMvc
			.perform(get("/audit").param("entity", "visit")
				.param("from", from.toString())
				.param("to", to.toString())
				.param("page", "2")
				.param("size", "100"))
			.andExpect(status().isOk());
		verify(repository).search(AuditEntityType.VISIT, from, to, PageRequest.of(2, 100));
	}

	@Test
	void badInputIs400() throws Exception {
		for (String q : new String[] { "entity=cat", "from=yesterday", "to=nope",
				"from=2025-02-01T00:00:00Z&to=2025-01-01T00:00:00Z", "page=-1", "size=101", "size=0", "page=abc" }) {
			mockMvc.perform(get("/audit?" + q)).andExpect(status().isBadRequest());
		}
		verifyNoInteractions(repository);
	}

}
