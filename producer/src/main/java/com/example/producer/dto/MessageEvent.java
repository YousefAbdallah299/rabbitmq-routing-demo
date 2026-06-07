package com.example.producer.dto;

import java.time.Instant;

public record MessageEvent(
		String id,
		String sender,
		String content,
		MessageRoute route,
		Instant publishedAt) {
}
