package com.shorturl.auth.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shorturl.auth.model.AuthRequest;
import com.shorturl.auth.service.AuthService;
import com.shorturl.common.model.ApiResponse;
import com.shorturl.exception.EmptyFieldException;
import com.shorturl.exception.InvalidTokenException;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	// Sign Up
	@PostMapping({ "", "/register" })
	public ResponseEntity<ApiResponse<Object>> createAccount(@RequestBody AuthRequest body) {
		validateCredentials(body);

		authService.createProfile(body.getUsername().trim().toLowerCase(Locale.ROOT), body.getPassword());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(new ApiResponse<>(HttpStatus.CREATED.value(), HttpStatus.CREATED.getReasonPhrase(), "account created"));
	}

	// Login
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<String>> login(@RequestBody AuthRequest body) {
		validateCredentials(body);

		String token = authService.login(body.getUsername().trim().toLowerCase(Locale.ROOT), body.getPassword());

		if (token == null) {
			throw new InvalidTokenException("invalid credentials");
		}

		return ResponseEntity.ok(new ApiResponse<>(HttpStatus.OK.value(), HttpStatus.OK.getReasonPhrase(), token));
	}

	private static void validateCredentials(AuthRequest body) {
		if (body == null) {
			throw new EmptyFieldException("Empty Field(s): username, password");
		}
		List<String> emptyFields = new ArrayList<>();
		if (body.getUsername() == null || body.getUsername().isBlank()) {
			emptyFields.add("username");
		}
		if (body.getPassword() == null || body.getPassword().isBlank()) {
			emptyFields.add("password");
		}
		if (!emptyFields.isEmpty()) {
			throw new EmptyFieldException("Empty Field(s): " + String.join(", ", emptyFields));
		}
	}
}
