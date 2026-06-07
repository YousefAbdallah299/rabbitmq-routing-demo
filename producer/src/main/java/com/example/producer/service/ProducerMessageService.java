package com.example.producer.service;

import com.example.producer.dto.MessageEvent;
import com.example.producer.dto.MessageRoute;
import com.example.producer.dto.PublishMessageRequest;
import com.example.producer.dto.PublishMessageResponse;
import com.example.producer.gateway.Publisher;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class ProducerMessageService {

	private final Publisher publisher;

	public ProducerMessageService(Publisher publisher) {
		this.publisher = publisher;
	}

	public PublishMessageResponse send(PublishMessageRequest request) {
		MessageRoute route = request.routeOrDefault();
		MessageEvent event = new MessageEvent(
				UUID.randomUUID().toString(),
				request.sender().trim(),
				request.content().trim(),
				route,
				Instant.now());

		publish(route, event);

		return new PublishMessageResponse(
				event.id(),
				event.sender(),
				event.content(),
				event.route(),
				"PUBLISHED",
				event.publishedAt());
	}

	private void publish(MessageRoute route, MessageEvent message) {
		if (route == MessageRoute.FANOUT) {
			publisher.sendToFanoutExchange(message);
			return;
		}

		publisher.sendToDirectExchange(message);
	}
}
