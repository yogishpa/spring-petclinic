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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ActorHolderTests {

	@AfterEach
	void cleanUp() {
		ActorHolder.clear();
	}

	@Test
	void defaultsToSystem() {
		assertThat(ActorHolder.get()).isEqualTo("system").isEqualTo(ActorHolder.DEFAULT_ACTOR);
	}

	@Test
	void returnsSetActor() {
		ActorHolder.set("alice");
		assertThat(ActorHolder.get()).isEqualTo("alice");
	}

	@Test
	void clearRestoresDefault() {
		ActorHolder.set("alice");
		ActorHolder.clear();
		assertThat(ActorHolder.get()).isEqualTo("system");
	}

	@Test
	void isThreadLocal() throws Exception {
		ActorHolder.set("alice");
		String[] other = new String[1];
		Thread t = new Thread(() -> other[0] = ActorHolder.get());
		t.start();
		t.join();
		assertThat(other[0]).isEqualTo("system");
		assertThat(ActorHolder.get()).isEqualTo("alice");
	}

}
