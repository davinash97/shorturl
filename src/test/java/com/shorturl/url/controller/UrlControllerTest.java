package com.shorturl.url.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.shorturl.exception.GlobalExceptionHandler;
import com.shorturl.url.service.UrlService;

@ExtendWith(MockitoExtension.class)
class UrlControllerTest {

	@Mock
	private UrlService urlService;

	private MockMvc mockMvc;
	private Authentication auth;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new UrlController(urlService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
		auth = new UsernamePasswordAuthenticationToken("alice", null, AuthorityUtils.NO_AUTHORITIES);
	}

	@Test
	void createShortUrl_validUrl_returnsCreated() throws Exception {
		when(urlService.encodeLongUrl("https://example.com/test", "alice")).thenReturn("1");

		mockMvc.perform(post("/api/v1/url").principal(auth).param("url", "https://example.com/test"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.response.token").value("1"))
				.andExpect(jsonPath("$.response.longUrl").value("https://example.com/test"));
	}

	@Test
	void createShortUrl_invalidUrl_returnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/v1/url").principal(auth).param("url", "http://"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void redirect_existingToken_returnsFound() throws Exception {
		when(urlService.getLongUrl("abc")).thenReturn("https://example.com");

		mockMvc.perform(get("/abc"))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", "https://example.com"));
	}

	@Test
	void redirect_missingToken_returnsNotFound() throws Exception {
		when(urlService.getLongUrl("abc")).thenReturn(null);

		mockMvc.perform(get("/abc"))
				.andExpect(status().isNotFound());
	}

	@Test
	void redirect_invalidTokenCharacters_returnsBadRequest() throws Exception {
		mockMvc.perform(get("/bad$token"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void createShortUrl_trimsWhitespaceBeforeEncoding() throws Exception {
		when(urlService.encodeLongUrl("https://example.com/trim", "alice")).thenReturn("2");

		mockMvc.perform(post("/api/v1/url").principal(auth).param("url", "  https://example.com/trim  "))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.response.longUrl").value("https://example.com/trim"));
	}

	@Test
	void createShortUrl_serviceReturnsNull_returnsInternalServerError() throws Exception {
		when(urlService.encodeLongUrl("https://example.com/fail", "alice")).thenReturn(null);

		mockMvc.perform(post("/api/v1/url").principal(auth).param("url", "https://example.com/fail"))
				.andExpect(status().isInternalServerError());
	}

	@Test
	void createShortUrl_exceedingMaxLength_returnsBadRequest() throws Exception {
		String longUrl = "https://example.com/" + "a".repeat(2040);

		mockMvc.perform(post("/api/v1/url").param("url", longUrl))
				.andExpect(status().isBadRequest());
	}

	@Test
	void createShortUrl_existingForUser_returnsOkWithExistingToken() throws Exception {
		when(urlService.findExistingToken("https://example.com/dup", "alice")).thenReturn("abc");

		mockMvc.perform(post("/api/v1/url").principal(auth).param("url", "https://example.com/dup"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code").value(200))
				.andExpect(jsonPath("$.response.token").value("abc"))
				.andExpect(jsonPath("$.response.longUrl").value("https://example.com/dup"));

		verify(urlService, never()).encodeLongUrl("https://example.com/dup", "alice");
	}
}
