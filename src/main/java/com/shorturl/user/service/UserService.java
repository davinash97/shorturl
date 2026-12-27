package com.shorturl.user.service;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shorturl.auth.repository.AuthRepository;
import com.shorturl.user.model.User;
import com.shorturl.user.repository.UserRepository;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final AuthRepository authRepository;

	public UserService(UserRepository userRepository, AuthRepository authRepository) {
		this.userRepository = userRepository;
		this.authRepository = authRepository;
	}

	@Transactional
	public User createProfile(UUID id, String username, String firstName, String lastName) {
		return userRepository.save(
				new User(id, username, firstName, lastName));
	}

	public User getProfile(String username) {
		return userRepository.getByUsername(username).orElse(null);
	}

	@Transactional
	public User updateProfile(String username, String firstName, String lastName) {
		User user = getProfile(username);
		if (user == null) {
			return null;
		}
		user.setFirstName(firstName);
		user.setLastName(lastName);
		return userRepository.save(user);
	}

	@Transactional
	public User deleteProfile(String username) {
		User user = getProfile(username);
		if (user == null) {
			return null;
		}
		userRepository.deleteById(user.getId());
		authRepository.deleteById(user.getId());
		return user;
	}
}
