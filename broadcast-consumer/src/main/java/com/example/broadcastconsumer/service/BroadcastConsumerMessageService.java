package com.example.broadcastconsumer.service;

import com.example.broadcastconsumer.dto.MessageEvent;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class BroadcastConsumerMessageService {

	private final String consumerName;
	private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

	public BroadcastConsumerMessageService(@Value("${consumer.display-name}") String consumerName) {
		this.consumerName = consumerName;
	}

	public SseEmitter streamMessages() {
		SseEmitter emitter = new SseEmitter(0L);
		emitters.add(emitter);
		emitter.onCompletion(() -> emitters.remove(emitter));
		emitter.onTimeout(() -> emitters.remove(emitter));
		emitter.onError(error -> emitters.remove(emitter));
		return emitter;
	}

	@RabbitListener(queues = "${rabbitmq.secondary.queue}", errorHandler = "messageListenerErrorHandler")
	public void receiveMessage(MessageEvent message) {
		publishToConnectedBrowsers(message.receivedBy(consumerName));
	}

	private void publishToConnectedBrowsers(MessageEvent message) {
		for (SseEmitter emitter : emitters) {
			try {
				emitter.send(SseEmitter.event()
						.name("message")
						.data(message));
			}
			catch (IOException ex) {
				emitter.completeWithError(ex);
				emitters.remove(emitter);
			}
		}
	}
}
