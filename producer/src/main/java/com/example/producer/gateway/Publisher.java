package com.example.producer.gateway;

import com.example.producer.config.RabbitMqConfig;
import com.example.producer.dto.MessageEvent;
import org.springframework.integration.annotation.Gateway;
import org.springframework.integration.annotation.MessagingGateway;

@MessagingGateway
public interface Publisher {

	@Gateway(requestChannel = RabbitMqConfig.DIRECT_MESSAGES_CHANNEL)
	void sendToDirectExchange(MessageEvent message);

	@Gateway(requestChannel = RabbitMqConfig.FANOUT_MESSAGES_CHANNEL)
	void sendToFanoutExchange(MessageEvent message);
}
