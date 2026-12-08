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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.hibernate.Session;
import org.hibernate.engine.spi.TransactionCompletionCallbacks.BeforeCompletionCallback;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.event.spi.EventSource;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostDeleteEvent;
import org.hibernate.event.spi.PostDeleteEventListener;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostInsertEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostUpdateEventListener;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.type.CollectionType;
import org.springframework.samples.petclinic.model.BaseEntity;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.stereotype.Component;

import jakarta.persistence.EntityManagerFactory;
import tools.jackson.databind.json.JsonMapper;

/**
 * Hibernate post-insert/update/delete listener that records Owner, Pet and Visit changes.
 * Pet and Visit are only saved by cascade from Owner, so the hook lives in Hibernate
 * rather than in a controller or repository.
 *
 * <p>
 * Writing strategy: each event registers a Hibernate before-transaction-completion
 * process. It runs after the flush has finished (never mid-flush), in the SAME
 * transaction as the change. A rolled-back change leaves no audit row, and a failed audit
 * write rolls the change back.
 */
@Component
public class AuditRecorder implements PostInsertEventListener, PostUpdateEventListener, PostDeleteEventListener {

	private final JsonMapper json = JsonMapper.builder().build();

	public AuditRecorder(EntityManagerFactory emf) {
		EventListenerRegistry registry = emf.unwrap(SessionFactoryImplementor.class)
			.getServiceRegistry()
			.getService(EventListenerRegistry.class);
		registry.appendListeners(EventType.POST_INSERT, this);
		registry.appendListeners(EventType.POST_UPDATE, this);
		registry.appendListeners(EventType.POST_DELETE, this);
	}

	@Override
	public void onPostInsert(PostInsertEvent event) {
		enqueue(event.getSession(), event.getEntity(), event.getId(), AuditAction.CREATE, null,
				snapshot(event.getPersister(), event.getState(), event.getId()));
	}

	@Override
	public void onPostUpdate(PostUpdateEvent event) {
		Map<String, Object> before = event.getOldState() == null ? null
				: snapshot(event.getPersister(), event.getOldState(), event.getId());
		Map<String, Object> after = snapshot(event.getPersister(), event.getState(), event.getId());
		if (Objects.equals(before, after)) {
			return; // no-op update: nothing changed in the entity's own columns
		}
		enqueue(event.getSession(), event.getEntity(), event.getId(), AuditAction.UPDATE, before, after);
	}

	@Override
	public void onPostDelete(PostDeleteEvent event) {
		enqueue(event.getSession(), event.getEntity(), event.getId(), AuditAction.DELETE,
				snapshot(event.getPersister(), event.getDeletedState(), event.getId()), null);
	}

	@Override
	public boolean requiresPostCommitHandling(EntityPersister persister) {
		return false;
	}

	private void enqueue(SharedSessionContractImplementor session, Object entity, Object id, AuditAction action,
			Map<String, Object> before, Map<String, Object> after) {
		AuditEntityType type = typeOf(entity); // AuditLog and anything else: null, never
												// audited
		if (type == null) {
			return;
		}
		String actor = ActorHolder.get();
		Instant at = Instant.now();
		// Runs in the same transaction, after Hibernate's flush, before commit.
		((EventSource) session).getActionQueue()
			.registerCallback((BeforeCompletionCallback) s -> ((Session) s)
				.persist(new AuditLog(type, (Integer) id, action, actor, at, write(before), write(after))));
	}

	private static AuditEntityType typeOf(Object entity) {
		if (entity instanceof Owner) {
			return AuditEntityType.OWNER;
		}
		if (entity instanceof Pet) {
			return AuditEntityType.PET;
		}
		if (entity instanceof Visit) {
			return AuditEntityType.VISIT;
		}
		return null;
	}

	/** Flat map of the entity's own columns; relations as ids, collections skipped. */
	private static Map<String, Object> snapshot(EntityPersister persister, Object[] state, Object id) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("id", id);
		String[] names = persister.getPropertyNames();
		for (int i = 0; i < names.length; i++) {
			if (persister.getPropertyTypes()[i] instanceof CollectionType) {
				continue;
			}
			Object value = state[i];
			map.put(names[i], value instanceof BaseEntity e ? e.getId() : value);
		}
		return map;
	}

	private String write(Map<String, Object> map) {
		return map == null ? null : json.writeValueAsString(map);
	}

}
