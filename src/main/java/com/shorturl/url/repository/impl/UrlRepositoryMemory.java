package com.shorturl.url.repository.impl;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.shorturl.url.repository.UrlRepository;

public class UrlRepositoryMemory implements UrlRepository {

	private final Map<String, String> store = new ConcurrentHashMap<>();
	private final Map<String, String> owners = new ConcurrentHashMap<>();
	private final AtomicLong idSequence = new AtomicLong(1);

	@Override
	public long nextId() {
		return idSequence.getAndIncrement();
	}

	@Override
	public String insertOne(String id, String url, String username) {
		if( id == null || url == null
			|| id.isBlank() || url.isBlank()) {
			return null;
		}
		store.put(id, url);
		if (username != null && !username.isBlank()) {
			owners.put(id, username);
		}
		return id;
	}

	public String findOwner(String id) {
		if (id == null || id.isBlank()) {
			return null;
		}
		return owners.get(id);
	}

	@Override
	public String findOne(String id) {
		if(id == null || id.isBlank()) {
			return null;
		}
		return store.getOrDefault(id, null);
	}

	@Override
	public String findTokenByLongUrlAndUsername(String longUrl, String username) {
		if (longUrl == null || longUrl.isBlank() || username == null || username.isBlank()) {
			return null;
		}
		for (Map.Entry<String, String> entry : store.entrySet()) {
			String token = entry.getKey();
			if (longUrl.equals(entry.getValue()) && username.equals(owners.get(token))) {
				return token;
			}
		}
		return null;
	}
}