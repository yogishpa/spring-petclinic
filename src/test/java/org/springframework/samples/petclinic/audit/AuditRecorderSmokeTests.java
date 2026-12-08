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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.OwnerRepository;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;

@SpringBootTest
class AuditRecorderSmokeTests {

	@Autowired
	OwnerRepository owners;

	@Autowired
	AuditLogRepository audit;

	@Autowired
	org.springframework.samples.petclinic.owner.PetTypeRepository types;

	@AfterEach
	void clearActor() {
		ActorHolder.clear();
	}

	private List<AuditLog> all() {
		return audit.search(null, null, null, PageRequest.of(0, 100)).getContent();
	}

	@Test
	void recordsCreateUpdatePetVisitAndSkipsNoOp() {
		ActorHolder.set("tester");
		Owner o = new Owner();
		o.setFirstName("Audit");
		o.setLastName("Smoke");
		o.setAddress("1 Main");
		o.setCity("X");
		o.setTelephone("1234567890");
		int base = all().size();
		owners.save(o);
		assertThat(all()).hasSize(base + 1);
		AuditLog create = all().get(0);
		assertThat(create.getAction()).isEqualTo(AuditAction.CREATE);
		assertThat(create.getEntityType()).isEqualTo(AuditEntityType.OWNER);
		assertThat(create.getActor()).isEqualTo("tester");
		assertThat(create.getBeforeJson()).isNull();
		assertThat(create.getAfterJson()).contains("\"city\":\"X\"");

		o = owners.findById(o.getId()).orElseThrow();
		owners.save(o); // no-op
		assertThat(all()).hasSize(base + 1);

		o.setCity("Y");
		owners.save(o);
		all().forEach(a -> System.out
			.println("ROW " + a.getId() + " " + a.getEntityType() + " " + a.getAction() + " " + a.getCreatedAt()));
		AuditLog upd = all().get(0);
		assertThat(upd.getAction()).isEqualTo(AuditAction.UPDATE);
		assertThat(upd.getBeforeJson()).contains("\"city\":\"X\"");
		assertThat(upd.getAfterJson()).contains("\"city\":\"Y\"");

		Pet pet = new Pet();
		pet.setName("Rex");
		pet.setBirthDate(java.time.LocalDate.of(2020, 1, 1));
		pet.setType(types.findPetTypes().get(0));
		o.addPet(pet);
		owners.save(o);
		assertThat(all().get(0).getEntityType()).isEqualTo(AuditEntityType.PET);

		o = owners.findById(o.getId()).orElseThrow();
		Visit v = new Visit();
		v.setDescription("checkup");
		o.addVisit(o.getPets().get(0).getId(), v);
		owners.save(o);
		assertThat(all().get(0).getEntityType()).isEqualTo(AuditEntityType.VISIT);
		assertThat(all().stream().noneMatch(a -> a.getAfterJson() != null && a.getAfterJson().contains("pets")))
			.isTrue();
	}

}
