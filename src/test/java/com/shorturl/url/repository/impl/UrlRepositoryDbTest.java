package com.shorturl.url.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@ExtendWith(MockitoExtension.class)
class UrlRepositoryDbTest {

	@Mock
	private JdbcTemplate jdbcTemplate;

	private UrlRepositoryDb repository;

	@BeforeEach
	void setUp() {
		repository = new UrlRepositoryDb(jdbcTemplate);
	}

	@Test
	void findOne_existingToken_returnsLongUrl() {
		when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq("abc")))
				.thenReturn("https://example.com");

		assertEquals("https://example.com", repository.findOne("abc"));
	}

	@Test
	void findOne_missingToken_returnsNull() {
		when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq("missing")))
				.thenThrow(new EmptyResultDataAccessException(1));

		assertNull(repository.findOne("missing"));
	}

	@Test
	void insertOne_collisionThenSuccess_retriesWithNewToken() {
		when(jdbcTemplate.update(anyString(), eq("1"), eq("https://example.com"), eq("alice"))).thenReturn(0);
		when(jdbcTemplate.queryForObject("SELECT nextval('url_id_seq')", Long.class)).thenReturn(2L);
		when(jdbcTemplate.update(anyString(), eq("2"), eq("https://example.com"), eq("alice"))).thenReturn(1);

		assertEquals("2", repository.insertOne("1", "https://example.com", "alice"));
	}

	@Test
	void insertOne_blankInput_throwsIllegalArgumentException() {
		assertThrows(IllegalArgumentException.class, () -> repository.insertOne(" ", "https://example.com", "alice"));
		assertThrows(IllegalArgumentException.class, () -> repository.insertOne("1", "", "alice"));
	}

	@Test
	void findTokenByLongUrlAndUsername_returnsExistingTokenOrNull() {
		when(jdbcTemplate.query(anyString(), ArgumentMatchers.<RowMapper<String>>any(), eq("alice"), eq("https://example.com")))
				.thenReturn(List.of("abc"));
		when(jdbcTemplate.query(anyString(), ArgumentMatchers.<RowMapper<String>>any(), eq("bob"), eq("https://example.com")))
				.thenReturn(List.of());

		assertEquals("abc", repository.findTokenByLongUrlAndUsername("https://example.com", "alice"));
		assertNull(repository.findTokenByLongUrlAndUsername("https://example.com", "bob"));
		assertNull(repository.findTokenByLongUrlAndUsername("https://example.com", null));
		assertNull(repository.findTokenByLongUrlAndUsername("https://example.com", " "));
	}
}
