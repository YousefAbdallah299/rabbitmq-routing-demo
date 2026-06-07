package com.example.producer.config;

import com.example.producer.dto.MessageEvent;
import java.util.Map;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.amqp.autoconfigure.RabbitTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.amqp.dsl.Amqp;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.messaging.MessageChannel;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableIntegration
public class RabbitMqConfig {

	public static final String DIRECT_MESSAGES_CHANNEL = "directMessagesChannel";
	public static final String FANOUT_MESSAGES_CHANNEL = "fanoutMessagesChannel";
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
	RabbitTemplateCustomizer rabbitTemplateJsonCustomizer(MessageConverter jsonMessageConverter) {
		return rabbitTemplate -> rabbitTemplate.setMessageConverter(jsonMessageConverter);
	}

	@Bean
	DirectExchange directMessagesExchange(@Value("${rabbitmq.direct.exchange}") String exchangeName) {
		return new DirectExchange(exchangeName, true, false);
	}

	@Bean
	FanoutExchange fanoutMessagesExchange(@Value("${rabbitmq.fanout.exchange}") String exchangeName) {
		return new FanoutExchange(exchangeName, true, false);
	}

	@Bean(name = DIRECT_MESSAGES_CHANNEL)
	MessageChannel directMessagesChannel() {
		return new DirectChannel();
	}

	@Bean(name = FANOUT_MESSAGES_CHANNEL)
	MessageChannel fanoutMessagesChannel() {
		return new DirectChannel();
	}

	@Bean
	IntegrationFlow directMessagesOutboundFlow(
			RabbitTemplate rabbitTemplate,
			@Value("${rabbitmq.direct.exchange}") String exchangeName,
			@Value("${rabbitmq.direct.routing-key}") String routingKey) {
		return IntegrationFlow.from(DIRECT_MESSAGES_CHANNEL)
				.handle(Amqp.outboundAdapter(rabbitTemplate)
						.exchangeName(exchangeName)
						.routingKey(routingKey))
				.get();
	}

	@Bean
	IntegrationFlow fanoutMessagesOutboundFlow(
			RabbitTemplate rabbitTemplate,
			@Value("${rabbitmq.fanout.exchange}") String exchangeName) {
		return IntegrationFlow.from(FANOUT_MESSAGES_CHANNEL)
				.handle(Amqp.outboundAdapter(rabbitTemplate)
						.exchangeName(exchangeName))
				.get();
	}
}
