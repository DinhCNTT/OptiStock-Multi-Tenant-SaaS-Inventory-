package com.optistock.backend.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${optistock.rabbitmq.queue.email}")
    private String queueName;

    @Value("${optistock.rabbitmq.exchange.email}")
    private String exchangeName;

    @Value("${optistock.rabbitmq.routingkey.email}")
    private String routingKey;

    @Bean
    public Queue emailQueue() {
        return new Queue(queueName, true); // durable = true
    }

    @Bean
    public DirectExchange emailExchange() {
        return new DirectExchange(exchangeName);
    }

    @Bean
    public Binding emailBinding(Queue emailQueue, DirectExchange emailExchange) {
        return BindingBuilder.bind(emailQueue)
                .to(emailExchange)
                .with(routingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
