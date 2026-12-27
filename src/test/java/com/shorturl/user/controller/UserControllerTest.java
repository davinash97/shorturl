package com.shorturl.user.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.shorturl.auth.model.AuthDto;
import com.shorturl.auth.service.AuthService;
import com.shorturl.exception.GlobalExceptionHandler;
import com.shorturl.user.model.User;
import com.shorturl.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

	@Mock
	private UserService userService;

	@Mock
	private AuthService authService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private MockMvc mockMvc;
	private Authentication auth;
	private UUID userId;
	private AuthDto authDto;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService, authService, passwordEncoder))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
		auth = new UsernamePasswordAuthenticationToken("alice", null, AuthorityUtils.NO_AUTHORITIES);
		userId = UUID.randomUUID();
		authDto = new AuthDto() {
			@Override
			public UUID getId() {
				return userId;
			}

			@Override
			public String getUsername() {
				return "alice";
			}

			@Override
			public String getPassword() {
				return "hashed";
			}
		};
	}

	@Test
	void createProfile_validRequest_returnsCreated() throws Exception {
		User created = new User(userId, "alice", "Alice", "Smith");
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
		when(userService.getProfile("alice")).thenReturn(null);
		when(userService.createProfile(userId, "alice", "Alice", "Smith")).thenReturn(created);

		mockMvc.perform(post("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"first_name\":\" Alice \",\"last_name\":\" Smith \",\"password\":\"secret\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.code").value(201))
				.andExpect(jsonPath("$.response.username").value("alice"));
	}

	@Test
	void createProfile_missingNameFields_returnsBadRequest() throws Exception {
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);

		mockMvc.perform(post("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"first_name\":\"\",\"last_name\":null,\"password\":\"secret\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void createProfile_alreadyExists_returnsConflict() throws Exception {
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
		when(userService.getProfile("alice")).thenReturn(new User(userId, "alice", "Alice", "Smith"));

		mockMvc.perform(post("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"first_name\":\"Alice\",\"last_name\":\"Smith\",\"password\":\"secret\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void getProfile_missing_returnsNotFound() throws Exception {
		when(userService.getProfile("alice")).thenReturn(null);

		mockMvc.perform(get("/api/v1/user").principal(auth))
				.andExpect(status().isNotFound());
	}

	@Test
	void getProfile_existing_returnsOk() throws Exception {
		when(userService.getProfile("alice")).thenReturn(new User(userId, "alice", "Alice", "Smith"));

		mockMvc.perform(get("/api/v1/user").principal(auth))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response.firstName").value("Alice"));
	}

	@Test
	void updateProfile_validRequest_returnsUpdated() throws Exception {
		User existing = new User(userId, "alice", "Alice", "Smith");
		User updated = new User(userId, "alice", "Alicia", "Jones");
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
		when(userService.getProfile("alice")).thenReturn(existing);
		when(userService.updateProfile("alice", "Alicia", "Jones")).thenReturn(updated);

		mockMvc.perform(put("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"first_name\":\"Alicia\",\"last_name\":\"Jones\",\"password\":\"secret\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response.firstName").value("Alicia"));
	}

	@Test
	void deleteProfile_existing_returnsDeletedUser() throws Exception {
		User deleted = new User(userId, "alice", "Alice", "Smith");
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
		when(userService.deleteProfile("alice")).thenReturn(deleted);

		mockMvc.perform(delete("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"password\":\"secret\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.response.username").value("alice"));
	}

	@Test
	void deleteProfile_missing_returnsNotFound() throws Exception {
		when(authService.getProfileByUsername("alice")).thenReturn(authDto);
		when(passwordEncoder.matches("secret", "hashed")).thenReturn(true);
		when(userService.deleteProfile("alice")).thenReturn(null);

		mockMvc.perform(delete("/api/v1/user")
				.principal(auth)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"password\":\"secret\"}"))
				.andExpect(status().isNotFound());
	}
}
