package com.shorturl.url.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.shorturl.common.model.ApiResponse;
import com.shorturl.url.core.Base62Service;
import com.shorturl.url.exception.InvalidTokenException;
import com.shorturl.url.model.DTO.UrlDto;
import com.shorturl.url.service.UrlService;

import jakarta.validation.constraints.NotEmpty;

@RestController
@RequestMapping
public class UrlController {

	private static final int MAX_URL_LENGTH = 2048;

	private final UrlService urlService;

	public UrlController(UrlService urlService) {
		this.urlService = urlService;
	}

	@PostMapping("/api/v1/url")
	public ResponseEntity<ApiResponse<?>> createShortUrl(
			@RequestParam @NotEmpty String url,
			Authentication authentication) {

		String trimmedUrl = url.trim();
		if (!isValidHttpUrl(trimmedUrl)) {
			return ResponseEntity.badRequest()
					.body(new ApiResponse<>(HttpStatus.BAD_REQUEST.value(),
							HttpStatus.BAD_REQUEST.getReasonPhrase(), "Invalid HTTP/HTTPS URL"));
		}

		String username = authentication != null ? authentication.getName() : null;
		String existingToken = urlService.findExistingToken(trimmedUrl, username);
		if (existingToken != null) {
			return ResponseEntity.ok(
					new ApiResponse<>(
							HttpStatus.OK.value(),
							HttpStatus.OK.getReasonPhrase(),
							new UrlDto(existingToken, trimmedUrl)));
		}

		String token = urlService.encodeLongUrl(trimmedUrl, username);
		if (token == null) {
			return ResponseEntity.internalServerError()
					.body(new ApiResponse<>(HttpStatus.INTERNAL_SERVER_ERROR.value(),
							HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(), "Failed to shorten URL"));
		}

		return ResponseEntity.status(HttpStatus.CREATED).body(
				new ApiResponse<>(
						HttpStatus.CREATED.value(),
						HttpStatus.CREATED.getReasonPhrase(),
						new UrlDto(token, trimmedUrl)));
	}

	@GetMapping("/{token}")
	public ResponseEntity<?> redirectWithPathVariable(@PathVariable @NotEmpty String token) {
		try {
			Base62Service.decode(token);
			String result = urlService.getLongUrl(token);
			if (result == null) {
				return ResponseEntity.notFound().build();
			}

			return ResponseEntity
					.status(HttpStatus.FOUND)
					.location(URI.create(result))
					.build();

		} catch (InvalidTokenException e) {
			return ResponseEntity
					.status(HttpStatus.BAD_REQUEST)
					.body(new ApiResponse<>(
							HttpStatus.BAD_REQUEST.value(),
							HttpStatus.BAD_REQUEST.getReasonPhrase(),
							token + " is not allowed"));
		}
	}

	private static boolean isValidHttpUrl(String rawUrl) {
		if (rawUrl == null || rawUrl.isBlank() || rawUrl.length() > MAX_URL_LENGTH) {
			return false;
		}
		try {
			URI uri = URI.create(rawUrl);
			String scheme = uri.getScheme();
			return scheme != null
					&& (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
					&& uri.getHost() != null
					&& !uri.getHost().isBlank();
		} catch (IllegalArgumentException e) {
			return false;
		}
	}
}
