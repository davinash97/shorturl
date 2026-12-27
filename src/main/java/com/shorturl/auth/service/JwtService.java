package com.shorturl.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private static final Logger logger = LoggerFactory.getLogger(JwtService.class);
	private static final String DEFAULT_DEV_SECRET = "dev-only-secret-change-in-production";

	private final Key signingKey;
	private final long expiration;

	public JwtService(
			@Value("${jwt.secret}") String secret,
			@Value("${jwt.expiration}") long expiration) {
		if (DEFAULT_DEV_SECRET.equals(secret)) {
			logger.warn("Using default development JWT secret — set JWT_SECRET in production!");
		}
		this.signingKey = deriveSignKey(secret);
		this.expiration = expiration;
	}

	private static Key deriveSignKey(String secret) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] keyBytes = md.digest(secret.getBytes(StandardCharsets.UTF_8));
			return Keys.hmacShaKeyFor(keyBytes);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 not available", e);
		}
	}

	public String generateToken(String username) {
		long now = System.currentTimeMillis();
		return Jwts.builder()
				.setSubject(username)
				.setIssuedAt(new Date(now))
				.setExpiration(new Date(now + expiration))
				.signWith(signingKey, SignatureAlgorithm.HS256)
				.compact();
	}

	public String extractUsername(String token) {
		try {
			Claims claims = Jwts.parserBuilder()
					.setSigningKey(signingKey)
					.build()
					.parseClaimsJws(token)
					.getBody();

			return claims.getSubject();
		} catch (JwtException | IllegalArgumentException e) {
			return null;
		}
	}
}
