package com.example.consumer.dto;

import java.time.Instant;

public record MessageEvent(
		String id,
		String sender,
		String content,
		String route,
		Instant publishedAt,
		Instant receivedAt,
		String consumerName) {

	public MessageEvent receivedBy(String consumerName) {
		return new MessageEvent(id, sender, content, route, publishedAt, Instant.now(), consumerName);
	}
}
