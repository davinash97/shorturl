package com.shorturl.user.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.shorturl.auth.model.AuthDto;
import com.shorturl.auth.service.AuthService;
import com.shorturl.common.model.ApiResponse;
import com.shorturl.exception.EmptyFieldException;
import com.shorturl.exception.UsernameNotAvailableException;
import com.shorturl.user.model.User;
import com.shorturl.user.model.UserDto;
import com.shorturl.user.service.UserService;

@RestController
@RequestMapping("/api/v1/user")
public class UserController {

	private static final Logger logger = LoggerFactory.getLogger(UserController.class);

	private final UserService userService;
	private final AuthService authService;
	private final PasswordEncoder passwordEncoder;

	public UserController(UserService userService, AuthService authService,
			PasswordEncoder passwordEncoder) {
		this.userService = userService;
		this.authService = authService;
		this.passwordEncoder = passwordEncoder;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<User>> createProfile(
			@RequestBody UserDto userDto,
			Authentication authentication) {
		String authUser = authentication.getName();
		AuthDto authDto = authService.getProfileByUsername(authUser);

		validatePassword(userDto, authUser, authDto);
		validateProfileFields(userDto);

		if (userService.getProfile(authUser) != null) {
			throw new UsernameNotAvailableException("Profile already exists for " + authUser);
		}

		User created = userService.createProfile(
				authDto.getId(),
				authUser,
				userDto.first_name().trim(),
				userDto.last_name().trim());

		return ResponseEntity.status(HttpStatus.CREATED).body(
				new ApiResponse<>(
						HttpStatus.CREATED.value(),
						HttpStatus.CREATED.getReasonPhrase(),
						created));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<User>> getProfile(Authentication authentication) {
		String authUser = authentication.getName();
		User user = userService.getProfile(authUser);
		if (user == null) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok(
				new ApiResponse<>(
						HttpStatus.OK.value(),
						HttpStatus.OK.getReasonPhrase(),
						user));
	}

	@PutMapping
	public ResponseEntity<ApiResponse<User>> updateProfile(@RequestBody UserDto userDto, Authentication authentication) {
		String authUser = authentication.getName();
		AuthDto authDto = authService.getProfileByUsername(authUser);

		validatePassword(userDto, authUser, authDto);
		validateProfileFields(userDto);

		User user = userService.getProfile(authUser);
		if (user == null) {
			return ResponseEntity.notFound().build();
		}

		return ResponseEntity.ok(
				new ApiResponse<>(
						HttpStatus.OK.value(),
						HttpStatus.OK.getReasonPhrase(),
						userService.updateProfile(authUser, userDto.first_name().trim(),
								userDto.last_name().trim())));
	}

	@DeleteMapping
	public ResponseEntity<ApiResponse<User>> deleteProfile(@RequestBody UserDto userDto,
			Authentication authentication) {
		String authUser = authentication.getName();
		AuthDto authDto = authService.getProfileByUsername(authUser);

		validatePassword(userDto, authUser, authDto);

		User deleted = userService.deleteProfile(authUser);
		if (deleted == null) {
			return ResponseEntity.notFound().build();
		}

		return ResponseEntity.ok(
				new ApiResponse<>(
						HttpStatus.OK.value(),
						HttpStatus.OK.getReasonPhrase(),
						deleted));
	}

	private void validatePassword(UserDto userDto, String authUser, AuthDto authDto) {
		if (authDto == null) {
			logger.debug("Auth profile for [{}] not found", authUser);
			throw new AccessDeniedException("authUser " + authUser + " not found");
		}

		if (authDto.getPassword() == null || authDto.getPassword().isBlank()) {
			logger.debug("Stored password is empty for [{}]", authUser);
			throw new AccessDeniedException(authUser + " is not authorized to make this change");
		}

		if (userDto == null || userDto.password() == null
				|| !passwordEncoder.matches(userDto.password(), authDto.getPassword())) {
			logger.debug("Invalid password provided for [{}]", authUser);
			throw new AccessDeniedException("invalid password");
		}
	}

	private static void validateProfileFields(UserDto userDto) {
		List<String> emptyFields = new ArrayList<>();
		if (userDto == null || userDto.first_name() == null || userDto.first_name().isBlank()) {
			emptyFields.add("first_name");
		}
		if (userDto == null || userDto.last_name() == null || userDto.last_name().isBlank()) {
			emptyFields.add("last_name");
		}
		if (!emptyFields.isEmpty()) {
			throw new EmptyFieldException("Empty Field(s): " + String.join(", ", emptyFields));
		}
	}
}