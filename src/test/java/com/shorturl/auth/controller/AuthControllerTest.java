package com.shorturl.auth.controller;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.shorturl.auth.service.AuthService;
import com.shorturl.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

	@Mock
	private AuthService authService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void createAccount_validRequest_returnsCreated() throws Exception {
		doNothing().when(authService).createProfile("alice", "secret123");

		mockMvc.perform(post("/api/v1/auth")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"alice\",\"password\":\"secret123\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.response").value("account created"));
	}

	@Test
	void createAccount_nullFields_returnsBadRequestWithoutNpe() throws Exception {
		mockMvc.perform(post("/api/v1/auth")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":null,\"password\":null}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value(400));
	}

	@Test
	void login_validCredentials_returnsToken() throws Exception {
		when(authService.login("alice", "secret123")).thenReturn("jwt-token");

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"alice\",\"password\":\"secret123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response").value("jwt-token"));
	}

	@Test
	void login_invalidCredentials_returnsUnauthorized() throws Exception {
		when(authService.login("alice", "wrong")).thenReturn(null);

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"alice\",\"password\":\"wrong\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value(401));
	}

	@Test
	void login_trimsUsernameWhitespace() throws Exception {
		when(authService.login("alice", "secret123")).thenReturn("jwt-token");

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"  alice  \",\"password\":\"secret123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response").value("jwt-token"));
	}
}
