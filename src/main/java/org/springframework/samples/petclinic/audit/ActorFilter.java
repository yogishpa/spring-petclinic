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

import java.io.IOException;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Stores the value of the X-Actor request header in {@link ActorHolder} for the duration
 * of the request. The header is unauthenticated and spoofable: it is a claimed actor, not
 * a verified identity. Missing or blank values become "anonymous". Non-web threads never
 * pass through here and keep the "system" default.
 */
@Component
public class ActorFilter extends OncePerRequestFilter {

	public static final String HEADER = "X-Actor";

	public static final String ANONYMOUS = "anonymous";

	static final int MAX_LENGTH = 100;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		ActorHolder.set(sanitize(request.getHeader(HEADER)));
		try {
			chain.doFilter(request, response);
		}
		finally {
			ActorHolder.clear();
		}
	}

	static String sanitize(String raw) {
		if (raw == null) {
			return ANONYMOUS;
		}
		StringBuilder sb = new StringBuilder(Math.min(raw.length(), MAX_LENGTH));
		for (int i = 0; i < raw.length() && sb.length() < MAX_LENGTH; i++) {
			char c = raw.charAt(i);
			if (!Character.isISOControl(c)) {
				sb.append(c);
			}
		}
		String result = sb.toString().strip();
		return result.isEmpty() ? ANONYMOUS : result;
	}

}
