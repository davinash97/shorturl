package com.shorturl.url.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shorturl.url.core.Base62Service;
import com.shorturl.url.exception.InvalidTokenException;
import com.shorturl.url.repository.UrlRepository;

@Service
public class UrlService {

	private static final Logger logger = LoggerFactory.getLogger(UrlService.class);
	private final UrlRepository urlRepository;

	public UrlService(UrlRepository urlRepository) {
		this.urlRepository = urlRepository;
	}

	@Transactional
	public String encodeLongUrl(String longUrl, String username) {
		if (longUrl == null || longUrl.isBlank()) {
			return null;
		}
		try {
			long generatedId = urlRepository.nextId();
			String token = Base62Service.encode(generatedId);
			return urlRepository.insertOne(token, longUrl.trim(), username);
		} catch (InvalidTokenException e) {
			logger.debug("Failed to encode URL", e);
			return null;
		}
	}

	public String getLongUrl(String token) {
		return urlRepository.findOne(token);
	}
}
