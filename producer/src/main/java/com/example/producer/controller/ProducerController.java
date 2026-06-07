package com.example.producer.controller;

import com.example.producer.dto.PublishMessageRequest;
import com.example.producer.dto.PublishMessageResponse;
import com.example.producer.service.ProducerMessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/producer/messages")
public class ProducerController {

	private final ProducerMessageService producerMessageService;

	public ProducerController(ProducerMessageService producerMessageService) {
		this.producerMessageService = producerMessageService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	public PublishMessageResponse send(@Valid @RequestBody PublishMessageRequest request) {
		return producerMessageService.send(request);
	}
}
