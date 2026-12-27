package com.shorturl.url.repository;

public interface UrlRepository {
	long nextId();

	String findOne(String key);

	String insertOne(String key, String url, String username);
}
