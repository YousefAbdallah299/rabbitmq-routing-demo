package com.example.producer.dto;

import java.time.Instant;

public record PublishMessageResponse(
		String id,
		String sender,
		String content,
		MessageRoute route,
		String status,
		Instant publishedAt) {
}
