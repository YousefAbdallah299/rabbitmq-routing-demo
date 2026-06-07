package com.example.producer.dto;

import jakarta.validation.constraints.NotBlank;

public record PublishMessageRequest(
		@NotBlank(message = "sender is required")
		String sender,

		@NotBlank(message = "content is required")
		String content,

		MessageRoute route) {

	public MessageRoute routeOrDefault() {
		return route == null ? MessageRoute.DIRECT : route;
	}
}
