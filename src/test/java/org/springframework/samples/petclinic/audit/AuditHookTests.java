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

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.PetType;
import org.springframework.samples.petclinic.owner.PetTypeRepository;
import org.springframework.samples.petclinic.owner.Visit;

/**
 * Hook tests. Not runnable until item 1 (Hibernate listener) is merged. Not transactional
 * on purpose: audit rows are written when the change commits.
 */
@SpringBootTest
@Disabled("needs item 1")
class AuditHookTests {

	@Autowired
	private OwnerRepository owners;

	@Autowired
	private PetTypeRepository types;

	@Autowired
	private AuditLogRepository audits;

	@AfterEach
	void cleanUp() {
		ActorHolder.clear();
	}

	private Owner newOwner() {
		Owner o = new Owner();
		o.setFirstName("Audit");
		o.setLastName("Tester");
		o.setAddress("1 Main St");
		o.setCity("Town");
		o.setTelephone("1234567890");
		return o;
	}

	private List<AuditLog> rows(AuditEntityType type, Integer id) {
		return audits.search(type, null, null, PageRequest.of(0, 100))
			.getContent()
			.stream()
			.filter(a -> id.equals(a.getEntityId()))
			.toList();
	}

	@Test
	void createOwnerWritesCreateRowWithAfterOnly() {
		ActorHolder.set("alice");
		Owner saved = owners.save(newOwner());
		List<AuditLog> rows = rows(AuditEntityType.OWNER, saved.getId());
		assertThat(rows).hasSize(1);
		AuditLog row = rows.get(0);
		assertThat(row.getAction()).isEqualTo(AuditAction.CREATE);
		assertThat(row.getActor()).isEqualTo("alice");
		assertThat(row.getBeforeJson()).isNull();
		assertThat(row.getAfterJson()).contains("Audit", "Tester", "1 Main St");
	}

	@Test
	void updateOwnerWritesBeforeAndAfter() {
		Owner saved = owners.save(newOwner());
		saved.setCity("Elsewhere");
		owners.save(saved);
		AuditLog update = rows(AuditEntityType.OWNER, saved.getId()).stream()
			.filter(a -> a.getAction() == AuditAction.UPDATE)
			.findFirst()
			.orElseThrow();
		assertThat(update.getBeforeJson()).contains("Town");
		assertThat(update.getAfterJson()).contains("Elsewhere");
	}

	@Test
	void noOpUpdateWritesNoRow() {
		Owner saved = owners.save(newOwner());
		int before = rows(AuditEntityType.OWNER, saved.getId()).size();
		owners.save(owners.findById(saved.getId()).orElseThrow());
		assertThat(rows(AuditEntityType.OWNER, saved.getId())).hasSize(before);
	}

	@Test
	void addingPetAndVisitAuditsChildren() {
		Owner saved = owners.save(newOwner());
		PetType type = types.findPetTypes().get(0);
		Pet pet = new Pet();
		pet.setName("Rex");
		pet.setBirthDate(java.time.LocalDate.of(2020, 1, 1));
		pet.setType(type);
		saved.addPet(pet);
		saved = owners.save(saved);
		Pet persisted = saved.getPet("Rex");
		assertThat(rows(AuditEntityType.PET, persisted.getId())).extracting(AuditLog::getAction)
			.contains(AuditAction.CREATE);
		Visit visit = new Visit();
		visit.setDescription("checkup");
		saved.addVisit(persisted.getId(), visit);
		saved = owners.save(saved);
		Integer visitId = saved.getPet("Rex").getVisits().iterator().next().getId();
		assertThat(rows(AuditEntityType.VISIT, visitId)).extracting(AuditLog::getAction)
			.containsExactly(AuditAction.CREATE);
	}

	@Test
	void defaultActorIsSystem() {
		Owner saved = owners.save(newOwner());
		assertThat(rows(AuditEntityType.OWNER, saved.getId()).get(0).getActor()).isEqualTo("system");
	}

	@Test
	void deleteOwnerWritesDeleteRowWithBeforeOnly() {
		Owner saved = owners.save(newOwner());
		owners.delete(saved);
		AuditLog del = rows(AuditEntityType.OWNER, saved.getId()).stream()
			.filter(a -> a.getAction() == AuditAction.DELETE)
			.findFirst()
			.orElseThrow();
		assertThat(del.getBeforeJson()).contains("Audit");
		assertThat(del.getAfterJson()).isNull();
	}

	@Test
	void auditLogDoesNotAuditItself() {
		owners.save(newOwner());
		long total = audits.count();
		assertThat(audits.search(null, null, null, PageRequest.of(0, 100))
			.getContent()
			.stream()
			.filter(a -> a.getEntityType() == null)).isEmpty();
		assertThat(total).isPositive();
	}

}
