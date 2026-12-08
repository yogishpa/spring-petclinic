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

/**
 * Holds the claimed actor of the current thread. Defaults to "system" when unset.
 */
public final class ActorHolder {

	public static final String DEFAULT_ACTOR = "system";

	private static final ThreadLocal<String> ACTOR = new ThreadLocal<>();

	private ActorHolder() {
	}

	public static String get() {
		String actor = ACTOR.get();
		return actor != null ? actor : DEFAULT_ACTOR;
	}

	public static void set(String actor) {
		ACTOR.set(actor);
	}

	public static void clear() {
		ACTOR.remove();
	}

}
