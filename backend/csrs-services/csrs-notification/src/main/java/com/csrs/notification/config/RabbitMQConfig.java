package com.csrs.notification.config;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String VIOLATION_QUEUE = "violation.queue";
    public static final String AI_EVENT_QUEUE = "ai.event.queue";
    public static final String CSRS_EXCHANGE = "csrs.exchange";

    @Bean public Queue notificationQueue() { return QueueBuilder.durable(NOTIFICATION_QUEUE).build(); }
    @Bean public Queue violationQueue() { return QueueBuilder.durable(VIOLATION_QUEUE).build(); }
    @Bean public Queue aiEventQueue() { return QueueBuilder.durable(AI_EVENT_QUEUE).build(); }
    @Bean public TopicExchange csrsExchange() { return new TopicExchange(CSRS_EXCHANGE); }
    @Bean public Binding bindNotification() { return BindingBuilder.bind(notificationQueue()).to(csrsExchange()).with("notification.#"); }
    @Bean public Binding bindViolation() { return BindingBuilder.bind(violationQueue()).to(csrsExchange()).with("violation.#"); }
    @Bean public Binding bindAiEvent() { return BindingBuilder.bind(aiEventQueue()).to(csrsExchange()).with("ai.#"); }
}