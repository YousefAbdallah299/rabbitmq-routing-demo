package com.example.consumer.controller;

import com.example.consumer.service.ConsumerMessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/consumer/messages")
public class ConsumerController {

	private final ConsumerMessageService consumerMessageService;

	public ConsumerController(ConsumerMessageService consumerMessageService) {
		this.consumerMessageService = consumerMessageService;
	}

	@GetMapping("/stream")
	public SseEmitter streamMessages() {
		return consumerMessageService.streamMessages();
	}
}
