package com.example.consumer.config;

import com.example.consumer.dto.MessageEvent;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.listener.api.RabbitListenerErrorHandler;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RabbitMqConfig {

	private static final String MESSAGE_EVENT_TYPE_ID = "messageEvent";

	@Bean
	MessageConverter jsonMessageConverter(JsonMapper jsonMapper) {
		JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter(jsonMapper);
		DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();
		typeMapper.setIdClassMapping(Map.of(MESSAGE_EVENT_TYPE_ID, MessageEvent.class));
		converter.setJavaTypeMapper(typeMapper);
		return converter;
	}

	@Bean
	SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
			SimpleRabbitListenerContainerFactoryConfigurer configurer,
			ConnectionFactory connectionFactory,
			MessageConverter jsonMessageConverter) {
		SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
		configurer.configure(factory, connectionFactory);
		factory.setMessageConverter(jsonMessageConverter);
		factory.setContainerCustomizer(container -> container.setDefaultRequeueRejected(false));
		return factory;
	}

	@Bean
	RabbitListenerErrorHandler messageListenerErrorHandler() {
		return (amqpMessage, channel, message, exception) -> {
			String body = new String(amqpMessage.getBody(), StandardCharsets.UTF_8);
			throw new AmqpRejectAndDontRequeueException(
					"RabbitMQ listener failed; message will be rejected for dead-lettering: " + body, exception);
		};
	}

	@Bean
	Queue primaryMessagesQueue(
			@Value("${rabbitmq.primary.queue}") String queueName,
			@Value("${rabbitmq.dead-letter.exchange}") String deadLetterExchangeName,
			@Value("${rabbitmq.primary.dead-letter-routing-key}") String deadLetterRoutingKey) {
		return QueueBuilder.durable(queueName)
				.withArgument("x-dead-letter-exchange", deadLetterExchangeName)
				.withArgument("x-dead-letter-routing-key", deadLetterRoutingKey)
				.build();
	}

	@Bean
	DirectExchange directMessagesExchange(@Value("${rabbitmq.direct.exchange}") String exchangeName) {
		return new DirectExchange(exchangeName, true, false);
	}

	@Bean
	Binding directMessagesBinding(
			Queue primaryMessagesQueue,
			DirectExchange directMessagesExchange,
			@Value("${rabbitmq.direct.routing-key}") String routingKey) {
		return BindingBuilder.bind(primaryMessagesQueue).to(directMessagesExchange).with(routingKey);
	}

	@Bean
	FanoutExchange fanoutMessagesExchange(@Value("${rabbitmq.fanout.exchange}") String exchangeName) {
		return new FanoutExchange(exchangeName, true, false);
	}

	@Bean
	Binding fanoutMessagesBinding(Queue primaryMessagesQueue, FanoutExchange fanoutMessagesExchange) {
		return BindingBuilder.bind(primaryMessagesQueue).to(fanoutMessagesExchange);
	}

	@Bean
	DirectExchange deadLetterExchange(@Value("${rabbitmq.dead-letter.exchange}") String exchangeName) {
		return new DirectExchange(exchangeName, true, false);
	}

	@Bean
	Queue primaryMessagesDeadLetterQueue(@Value("${rabbitmq.primary.dead-letter-queue}") String queueName) {
		return QueueBuilder.durable(queueName).build();
	}

	@Bean
	Binding primaryMessagesDeadLetterBinding(
			Queue primaryMessagesDeadLetterQueue,
			DirectExchange deadLetterExchange,
			@Value("${rabbitmq.primary.dead-letter-routing-key}") String routingKey) {
		return BindingBuilder.bind(primaryMessagesDeadLetterQueue).to(deadLetterExchange).with(routingKey);
	}
}
