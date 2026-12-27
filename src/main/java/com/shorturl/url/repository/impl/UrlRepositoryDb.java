package com.shorturl.url.repository.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.shorturl.url.core.Base62Service;
import com.shorturl.url.repository.UrlRepository;

@Repository
public class UrlRepositoryDb implements UrlRepository {

	private static final Logger logger = LoggerFactory.getLogger(UrlRepositoryDb.class);
	private static final int MAX_INSERT_ATTEMPTS = 5;

	private final JdbcTemplate jdbcTemplate;

	public UrlRepositoryDb(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public long nextId() {
		Long id = jdbcTemplate.queryForObject("SELECT nextval('url_id_seq')", Long.class);
		if (id == null) {
			throw new IllegalStateException("Failed to fetch next ID from url_id_seq");
		}
		return id;
	}

	@Override
	public String findOne(String token) {
		logger.debug("Fetching URL from DB for [{}]", token);
		try {
			return jdbcTemplate.queryForObject(
					"SELECT long_url FROM urls WHERE token = ?",
					String.class,
					token);
		} catch (EmptyResultDataAccessException e) {
			return null;
		}
	}

	@Override
	public String findTokenByLongUrlAndUsername(String longUrl, String username) {
		if (longUrl == null || longUrl.isBlank() || username == null || username.isBlank()) {
			return null;
		}
		logger.debug("Checking existing token for [{}] and URL [{}]", username, longUrl);
		var tokens = jdbcTemplate.query(
				"SELECT token FROM urls WHERE username = ? AND long_url = ? ORDER BY id ASC LIMIT 1",
				(rs, rowNum) -> rs.getString("token"),
				username,
				longUrl);
		return tokens.isEmpty() ? null : tokens.get(0);
	}

	@Override
	@Transactional
	public String insertOne(String token, String longUrl, String username) {
		if (token == null || token.isBlank() || longUrl == null || longUrl.isBlank()) {
			throw new IllegalArgumentException("Token and longUrl must not be null or blank");
		}
		String candidateToken = token;
		String sql = "INSERT INTO urls (token, long_url, username) VALUES (?, ?, ?) ON CONFLICT (token) DO NOTHING";

		for (int attempt = 0; attempt < MAX_INSERT_ATTEMPTS; attempt++) {
			logger.debug("Inserting [{}] -> [{}] for [{}] in DB (attempt {})",
					candidateToken, longUrl, username, attempt + 1);
			int rowsAffected = jdbcTemplate.update(sql, candidateToken, longUrl, username);
			if (rowsAffected > 0) {
				return candidateToken;
			}
			logger.debug("Token [{}] already exists, generating new token", candidateToken);
			candidateToken = Base62Service.encode(nextId());
		}

		throw new IllegalStateException("Failed to insert unique short URL token after " + MAX_INSERT_ATTEMPTS + " attempts");
	}
}
