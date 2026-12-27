package com.shorturl.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shorturl.auth.repository.AuthRepository;
import com.shorturl.user.model.User;
import com.shorturl.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private AuthRepository authRepository;

	private UserService userService;

	@BeforeEach
	void setUp() {
		userService = new UserService(userRepository, authRepository);
	}

	@Test
	void updateProfile_existingUser_mutatesAndSaves() {
		UUID id = UUID.randomUUID();
		User existing = new User(id, "alice", "Alice", "Old");
		when(userRepository.getByUsername("alice")).thenReturn(Optional.of(existing));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

		User updated = userService.updateProfile("alice", "Alicia", "New");

		assertEquals("Alicia", updated.getFirstName());
		assertEquals("New", updated.getLastName());
		assertEquals(id, updated.getId());
		verify(userRepository).save(existing);
	}

	@Test
	void updateProfile_missingUser_returnsNull() {
		when(userRepository.getByUsername("ghost")).thenReturn(Optional.empty());

		assertNull(userService.updateProfile("ghost", "A", "B"));
	}

	@Test
	void deleteProfile_existingUser_deletesAndReturnsUser() {
		UUID id = UUID.randomUUID();
		User existing = new User(id, "alice", "Alice", "Smith");
		when(userRepository.getByUsername("alice")).thenReturn(Optional.of(existing));

		User deleted = userService.deleteProfile("alice");

		assertEquals(existing, deleted);
		verify(userRepository).deleteById(id);
		verify(authRepository).deleteById(id);
	}

	@Test
	void deleteProfile_missingUser_returnsNull() {
		when(userRepository.getByUsername("ghost")).thenReturn(Optional.empty());

		assertNull(userService.deleteProfile("ghost"));
	}
}
