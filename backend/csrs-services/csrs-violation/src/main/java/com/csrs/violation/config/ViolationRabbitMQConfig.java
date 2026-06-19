package com.csrs.violation.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 违规服务专用RabbitMQ配置 — 使用独立队列避免与通知服务竞争消费
 */
@Configuration
public class ViolationRabbitMQConfig {

    /** 违规处理队列（信用分扣减），独立于通知服务的 violation.queue */
    public static final String VIOLATION_PROCESS_QUEUE = "violation.process.queue";

    @Bean
    public Queue violationProcessQueue() {
        return QueueBuilder.durable(VIOLATION_PROCESS_QUEUE).build();
    }

    @Bean
    public Binding bindViolationProcess() {
        return BindingBuilder.bind(violationProcessQueue())
                .to(new TopicExchange("csrs.exchange"))
                .with("violation.#");
    }
}
