package com.example.broadcastconsumer.controller;

import com.example.broadcastconsumer.service.BroadcastConsumerMessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/broadcast-consumer/messages")
public class BroadcastConsumerController {

	private final BroadcastConsumerMessageService broadcastConsumerMessageService;

	public BroadcastConsumerController(BroadcastConsumerMessageService broadcastConsumerMessageService) {
		this.broadcastConsumerMessageService = broadcastConsumerMessageService;
	}

	@GetMapping("/stream")
	public SseEmitter streamMessages() {
		return broadcastConsumerMessageService.streamMessages();
	}
}
