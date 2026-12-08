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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {

	/**
	 * Null-tolerant search: a null argument means "no filter". Ordered by createdAt desc,
	 * id desc. Null params are cast so PostgreSQL can infer their type.
	 */
	@Query("""
			select a from AuditLog a
			where (cast(:type as string) is null or a.entityType = :type)
			  and (cast(:from as Instant) is null or a.createdAt >= :from)
			  and (cast(:to as Instant) is null or a.createdAt <= :to)
			order by a.createdAt desc, a.id desc
			""")
	Page<AuditLog> search(@Param("type") AuditEntityType type, @Param("from") Instant from, @Param("to") Instant to,
			Pageable pageable);

}
