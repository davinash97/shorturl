package com.shorturl.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

	@Test
	void generateAndExtractUsername_roundTrip() {
		JwtService jwtService = new JwtService("test-secret-key-for-unit-tests", 60_000L);

		String token = jwtService.generateToken("alice");

		assertEquals("alice", jwtService.extractUsername(token));
	}

	@Test
	void extractUsername_invalidToken_returnsNull() {
		JwtService jwtService = new JwtService("test-secret-key-for-unit-tests", 60_000L);

		assertNull(jwtService.extractUsername("not-a-jwt"));
	}

	@Test
	void extractUsername_expiredToken_returnsNull() {
		JwtService jwtService = new JwtService("test-secret-key-for-unit-tests", -1_000L);

		String token = jwtService.generateToken("alice");

		assertNull(jwtService.extractUsername(token));
	}

	@Test
	void extractUsername_differentSecret_returnsNull() {
		JwtService issuer = new JwtService("secret-one", 60_000L);
		JwtService verifier = new JwtService("secret-two", 60_000L);

		String token = issuer.generateToken("alice");

		assertNull(verifier.extractUsername(token));
	}
}
