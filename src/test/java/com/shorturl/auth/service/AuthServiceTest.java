package com.shorturl.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.shorturl.auth.model.AuthRequest;
import com.shorturl.auth.repository.AuthRepository;
import com.shorturl.exception.UsernameNotAvailableException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private AuthRepository authRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	private AuthService authService;

	@BeforeEach
	void setUp() {
		authService = new AuthService(authRepository, passwordEncoder, jwtService);
	}

	@Test
	void createProfile_newUsername_savesEncodedPassword() {
		when(authRepository.existsByUsername("alice")).thenReturn(false);
		when(passwordEncoder.encode("secret123")).thenReturn("hashed");
		when(authRepository.save(any(AuthRequest.class))).thenAnswer(inv -> inv.getArgument(0));

		authService.createProfile("alice", "secret123");

		verify(authRepository).save(any(AuthRequest.class));
	}

	@Test
	void createProfile_existingUsername_throwsConflict() {
		when(authRepository.existsByUsername("alice")).thenReturn(true);

		assertThrows(UsernameNotAvailableException.class,
				() -> authService.createProfile("alice", "secret123"));
	}

	@Test
	void login_validCredentials_returnsToken() {
		AuthRequest stored = new AuthRequest("alice", "hashed");
		when(authRepository.findByUsername("alice")).thenReturn(Optional.of(stored));
		when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
		when(jwtService.generateToken("alice")).thenReturn("jwt-123");

		assertEquals("jwt-123", authService.login("alice", "secret123"));
	}

	@Test
	void login_wrongPassword_returnsNull() {
		AuthRequest stored = new AuthRequest("alice", "hashed");
		when(authRepository.findByUsername("alice")).thenReturn(Optional.of(stored));
		when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

		assertNull(authService.login("alice", "wrong"));
	}

	@Test
	void login_unknownUser_returnsNull() {
		when(authRepository.findByUsername("ghost")).thenReturn(Optional.empty());

		assertNull(authService.login("ghost", "secret123"));
	}
}
